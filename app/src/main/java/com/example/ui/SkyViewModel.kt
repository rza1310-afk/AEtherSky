package com.example.ui

import android.app.Application
import android.hardware.SensorManager
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.astronomy.AstroMath
import com.example.astronomy.CelestialCategory
import com.example.astronomy.ObserverLocation
import com.example.astronomy.OmmGpElement
import com.example.astronomy.ProjectedCelestialObject
import com.example.astronomy.SatelliteGroup
import com.example.astronomy.SatellitePassPrediction
import com.example.astronomy.SatellitePropagator
import com.example.astronomy.SkyEngine
import com.example.astronomy.SkySnapshot
import com.example.data.ObservatoryPreferencesRepository
import com.example.data.ObservatorySettings
import com.example.data.SatelliteRepository
import com.example.sensors.DeadReckoningState
import com.example.sensors.DeadReckoningTracker
import com.example.sensors.DeviceSkyOrientation
import com.example.sensors.LocationRepository
import com.example.sensors.PositioningTelemetry
import com.example.sensors.SkyOrientationTracker
import com.example.utils.CapturedSkyPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

data class SatelliteFeedState(
    val selectedGroup: SatelliteGroup = SatelliteGroup.STATIONS,
    val isLoading: Boolean = false,
    val elements: List<OmmGpElement> = emptyList(),
    val passes: List<SatellitePassPrediction> = emptyList(),
    val syncedEpochMs: Long? = null,
    val isFromCache: Boolean = false,
    val errorMessage: String? = null
)

data class SkyUiState(
    val snapshot: SkySnapshot,
    val settings: ObservatorySettings = ObservatorySettings(),
    val positioningTelemetry: PositioningTelemetry = PositioningTelemetry(),
    val satelliteFeed: SatelliteFeedState = SatelliteFeedState(),
    val trackedPass: SatellitePassPrediction? = null,
    val isArCameraActive: Boolean = false,
    val isFullscreen: Boolean = false,
    val isSensorTracking: Boolean = false,
    val sensorAvailable: Boolean = false,
    val sensorLowAccuracy: Boolean = false,
    val viewAzimuthDeg: Double = 180.0,
    val viewAltitudeDeg: Double = 32.0,
    val viewRollDeg: Double = 0.0,
    val fovVerticalDeg: Double = 58.0,
    val timeOffsetMinutes: Long = 0L,
    val isTimeScrubberOpen: Boolean = false,
    val isSettingsSheetOpen: Boolean = false,
    val centerTargetObject: ProjectedCelestialObject? = null,
    val inspectedObject: ProjectedCelestialObject? = null,
    val locateTargetId: String? = null,
    val searchQuery: String = "",
    val selectedCatalogCategory: CelestialCategory? = null,
    val isStandingLocationPending: Boolean = false,
    val lastCapturedPhoto: CapturedSkyPhoto? = null,
    val captureErrorMessage: String? = null
) {
    val locateTarget: ProjectedCelestialObject?
        get() = locateTargetId?.let { snapshot.objectById[it] }
}

private data class ViewportControlState(
    val isArCameraActive: Boolean = false,
    val isFullscreen: Boolean = false,
    val isSensorTracking: Boolean = false,
    val manualAzimuthDeg: Double = 185.0,
    val manualAltitudeDeg: Double = 34.0,
    val fovVerticalDeg: Double = 58.0,
    val isTimeScrubberOpen: Boolean = false,
    val isSettingsSheetOpen: Boolean = false,
    val inspectedObjectId: String? = null,
    val locateTargetId: String? = null,
    val trackedPass: SatellitePassPrediction? = null,
    val searchQuery: String = "",
    val selectedCatalogCategory: CelestialCategory? = null,
    val lastCapturedPhoto: CapturedSkyPhoto? = null,
    val captureErrorMessage: String? = null
)

class SkyViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = ObservatoryPreferencesRepository(application)
    private val locationRepo = LocationRepository(application)
    private val satelliteRepo = SatelliteRepository(application)
    val orientationTracker = SkyOrientationTracker(application)
    val deadReckoningTracker = DeadReckoningTracker(application)

    private val clockEpochFlow = MutableStateFlow(System.currentTimeMillis())
    private val timeOffsetMinutesFlow = MutableStateFlow(0L)
    private val satelliteFeedFlow = MutableStateFlow(SatelliteFeedState())

    private val viewportFlow = MutableStateFlow(ViewportControlState())
    private var hasAutoEnabledSensors = false

    private var lastPersistedAnchor: Pair<Double, Double>? = null
    private var lastPassCalcObserver: Pair<Double, Double>? = null
    private var lastPassCalcGroup: SatelliteGroup? = null
    private var lastPassCalcElementsCount: Int = -1
    private var lastPassCalcEpochMs: Long = 0L

    private val locationAndDrFlow = combine(
        locationRepo.anchorLocation,
        locationRepo.telemetry,
        deadReckoningTracker.state,
        prefsRepo.settingsFlow
    ) { anchor, telemetry, drState: DeadReckoningState, settings: ObservatorySettings ->
        val effectiveObserver: ObserverLocation
        val pending: Boolean

        if (settings.autoDetectLocation) {
            val baseLat: Double
            val baseLon: Double
            val labelPrefix: String
            if (anchor != null) {
                baseLat = anchor.latitudeDeg
                baseLon = anchor.longitudeDeg
                labelPrefix = if (drState.totalDisplacementMeters >= 1.5) "Standing (DR)" else "Standing Here"
                pending = false
            } else if (settings.savedStandingLatDeg != null && settings.savedStandingLonDeg != null) {
                baseLat = settings.savedStandingLatDeg
                baseLon = settings.savedStandingLonDeg
                labelPrefix = "Standing (Cached)"
                pending = !telemetry.hasCoarseLocation && !telemetry.hasFineLocation
            } else {
                val fallback = SkyEngine.presetLocations.first()
                baseLat = fallback.latitudeDeg
                baseLon = fallback.longitudeDeg
                labelPrefix = "Awaiting GPS/Wi-Fi"
                pending = true
            }

            val (drLat, drLon) = DeadReckoningTracker.applyDisplacement(
                anchorLatDeg = baseLat,
                anchorLonDeg = baseLon,
                northMeters = drState.deltaNorthMeters,
                eastMeters = drState.deltaEastMeters
            )
            effectiveObserver = if (anchor == null && settings.savedStandingLatDeg == null) {
                ObserverLocation(
                    id = "standing_pending",
                    name = "Standing Site • Grant Location",
                    latitudeDeg = drLat,
                    longitudeDeg = drLon,
                    isGps = false
                )
            } else {
                LocationRepository.formatObserverLocation(drLat, drLon, labelPrefix)
            }
        } else {
            effectiveObserver = SkyEngine.presetLocations.firstOrNull { it.id == settings.presetLocationId }
                ?: SkyEngine.presetLocations.first()
            pending = false
        }

        val combinedTelemetry = telemetry.copy(
            deadReckoningAvailable = drState.sensorAvailable,
            deadReckoningSteps = drState.stepCount,
            deadReckoningOffsetMeters = drState.totalDisplacementMeters
        )
        Triple(effectiveObserver, combinedTelemetry, Pair(settings, pending))
    }

    private val baseSkyFlow = combine(
        clockEpochFlow,
        timeOffsetMinutesFlow,
        locationAndDrFlow,
        satelliteFeedFlow,
        viewportFlow
    ) { nowMillis, offsetMin, (observer, telemetry, settingsPair), satFeed, vp ->
        val (settings, pending) = settingsPair
        orientationTracker.updateObserverForDeclination(observer.latitudeDeg, observer.longitudeDeg)
        val effectiveEpoch = nowMillis + offsetMin * 60_000L

        // Trigger background pass recalculation if observer moved > 0.05 deg or elements changed
        maybeRecomputeSatellitePasses(observer, effectiveEpoch, satFeed)

        val snapshot = SkyEngine.computeSnapshot(
            observer = observer,
            epochMillis = effectiveEpoch,
            satelliteElements = satFeed.elements,
            activePassTrajectory = vp.trackedPass?.trajectoryPoints ?: emptyList(),
            activeTrajectoryLabel = vp.trackedPass?.name
        )
        SkyComputationBundle(snapshot, settings, offsetMin, telemetry, pending, satFeed)
    }

    val uiState: StateFlow<SkyUiState> = combine(
        baseSkyFlow,
        orientationTracker.orientation,
        viewportFlow
    ) { bundle, sensorOri: DeviceSkyOrientation, vp: ViewportControlState ->
        val useSensors = vp.isSensorTracking && sensorOri.sensorAvailable
        val viewAz = if (useSensors) sensorOri.azimuthDeg else vp.manualAzimuthDeg
        val viewAlt = if (useSensors) sensorOri.altitudeDeg else vp.manualAltitudeDeg
        val viewRoll = if (useSensors) sensorOri.rollDeg else 0.0

        val centerObj = findCenterTarget(bundle.snapshot, viewAz, viewAlt, bundle.settings)
        val inspected = vp.inspectedObjectId?.let { bundle.snapshot.objectById[it] }

        SkyUiState(
            snapshot = bundle.snapshot,
            settings = bundle.settings,
            positioningTelemetry = bundle.telemetry,
            satelliteFeed = bundle.satFeed,
            trackedPass = vp.trackedPass,
            isArCameraActive = vp.isArCameraActive,
            isFullscreen = vp.isFullscreen,
            isSensorTracking = useSensors,
            sensorAvailable = sensorOri.sensorAvailable,
            sensorLowAccuracy = useSensors && sensorOri.sensorAccuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW,
            viewAzimuthDeg = viewAz,
            viewAltitudeDeg = viewAlt,
            viewRollDeg = viewRoll,
            fovVerticalDeg = vp.fovVerticalDeg,
            timeOffsetMinutes = bundle.offsetMin,
            isTimeScrubberOpen = vp.isTimeScrubberOpen,
            isSettingsSheetOpen = vp.isSettingsSheetOpen,
            centerTargetObject = centerObj,
            inspectedObject = inspected,
            locateTargetId = vp.locateTargetId,
            searchQuery = vp.searchQuery,
            selectedCatalogCategory = vp.selectedCatalogCategory,
            isStandingLocationPending = bundle.pending,
            lastCapturedPhoto = vp.lastCapturedPhoto,
            captureErrorMessage = vp.captureErrorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SkyUiState(
            snapshot = createInitialSnapshot()
        )
    )

    init {
        viewModelScope.launch {
            while (true) {
                delay(2_000L)
                clockEpochFlow.value = System.currentTimeMillis()
            }
        }
        viewModelScope.launch {
            orientationTracker.orientation.collect { ori ->
                deadReckoningTracker.updateHeading(ori.azimuthDeg)
            }
        }
        viewModelScope.launch {
            locationRepo.anchorLocation.collect { anchor ->
                if (anchor != null) {
                    val prev = lastPersistedAnchor
                    val movedSignificantly = prev == null ||
                        abs(prev.first - anchor.latitudeDeg) > 0.0001 ||
                        abs(prev.second - anchor.longitudeDeg) > 0.0001
                    if (movedSignificantly) {
                        lastPersistedAnchor = anchor.latitudeDeg to anchor.longitudeDeg
                        runCatching {
                            prefsRepo.saveStandingCoordinates(anchor.latitudeDeg, anchor.longitudeDeg)
                        }
                    }
                    deadReckoningTracker.resetOrigin()
                }
            }
        }
        viewModelScope.launch {
            runCatching {
                locationRepo.refreshEnvironmentSignals()
            }.onFailure {
                Log.e("SkyViewModel", "Initial environment signal check failed", it)
            }
            runCatching {
                fetchSatelliteGroup(SatelliteGroup.STATIONS, forceRefresh = false)
            }.onFailure {
                Log.e("SkyViewModel", "Initial satellite sync failed", it)
            }
        }
    }

    fun selectSatelliteGroup(group: SatelliteGroup) {
        if (satelliteFeedFlow.value.selectedGroup == group && satelliteFeedFlow.value.elements.isNotEmpty()) {
            return
        }
        fetchSatelliteGroup(group, forceRefresh = false)
    }

    fun refreshSatellitePasses() {
        fetchSatelliteGroup(satelliteFeedFlow.value.selectedGroup, forceRefresh = true)
    }

    private fun fetchSatelliteGroup(group: SatelliteGroup, forceRefresh: Boolean) {
        satelliteFeedFlow.update {
            it.copy(
                selectedGroup = group,
                isLoading = true,
                errorMessage = null
            )
        }
        viewModelScope.launch {
            val result = satelliteRepo.fetchGroupElements(group, forceRefresh)
            result.onSuccess { fetchRes ->
                val observer = uiState.value.snapshot.observer
                val effectiveEpoch = clockEpochFlow.value + timeOffsetMinutesFlow.value * 60_000L
                val passes = withContext(Dispatchers.Default) {
                    runCatching {
                        SatellitePropagator.predictPasses(
                            elements = fetchRes.elements,
                            group = group,
                            observer = observer,
                            startEpochMs = effectiveEpoch
                        )
                    }.onFailure { err ->
                        Log.e("SkyViewModel", "Satellite pass prediction failed for $group", err)
                    }.getOrDefault(emptyList())
                }
                lastPassCalcObserver = observer.latitudeDeg to observer.longitudeDeg
                lastPassCalcGroup = group
                lastPassCalcElementsCount = fetchRes.elements.size
                lastPassCalcEpochMs = effectiveEpoch

                satelliteFeedFlow.value = SatelliteFeedState(
                    selectedGroup = group,
                    isLoading = false,
                    elements = fetchRes.elements,
                    passes = passes,
                    syncedEpochMs = fetchRes.syncedEpochMs,
                    isFromCache = fetchRes.isFromCache,
                    errorMessage = null
                )
            }.onFailure { err ->
                satelliteFeedFlow.update {
                    it.copy(
                        selectedGroup = group,
                        isLoading = false,
                        errorMessage = "Unable to sync CelesTrak orbital data: ${err.localizedMessage ?: "network offline"}"
                    )
                }
            }
        }
    }

    private fun maybeRecomputeSatellitePasses(
        observer: ObserverLocation,
        effectiveEpoch: Long,
        satFeed: SatelliteFeedState
    ) {
        if (satFeed.elements.isEmpty() || satFeed.isLoading) return
        val prevObs = lastPassCalcObserver
        val obsChanged = prevObs == null ||
            abs(prevObs.first - observer.latitudeDeg) > 0.05 ||
            abs(prevObs.second - observer.longitudeDeg) > 0.05
        val timeChanged = abs(effectiveEpoch - lastPassCalcEpochMs) > 10 * 60_000L
        val groupChanged = lastPassCalcGroup != satFeed.selectedGroup || lastPassCalcElementsCount != satFeed.elements.size

        if (!obsChanged && !timeChanged && !groupChanged) return

        lastPassCalcObserver = observer.latitudeDeg to observer.longitudeDeg
        lastPassCalcGroup = satFeed.selectedGroup
        lastPassCalcElementsCount = satFeed.elements.size
        lastPassCalcEpochMs = effectiveEpoch

        val elementsSnapshot = satFeed.elements
        val groupSnapshot = satFeed.selectedGroup
        viewModelScope.launch {
            val passes = withContext(Dispatchers.Default) {
                runCatching {
                    SatellitePropagator.predictPasses(
                        elements = elementsSnapshot,
                        group = groupSnapshot,
                        observer = observer,
                        startEpochMs = effectiveEpoch
                    )
                }.onFailure { err ->
                    Log.e("SkyViewModel", "Satellite pass recomputation failed for $groupSnapshot", err)
                }.getOrDefault(emptyList())
            }
            satelliteFeedFlow.update { current ->
                if (current.selectedGroup == groupSnapshot && current.elements.size == elementsSnapshot.size) {
                    current.copy(passes = passes)
                } else {
                    current
                }
            }
        }
    }

    fun trackSatellitePass(pass: SatellitePassPrediction) {
        val satObjId = "sat_${pass.noradId}"
        val targetAz = if (pass.isActiveAt(uiState.value.snapshot.epochMillis)) {
            uiState.value.snapshot.objectById[satObjId]?.azimuthDeg ?: pass.peakAzimuthDeg
        } else {
            pass.peakAzimuthDeg
        }
        val targetAlt = if (pass.isActiveAt(uiState.value.snapshot.epochMillis)) {
            uiState.value.snapshot.objectById[satObjId]?.altitudeDeg ?: pass.maxAltitudeDeg
        } else {
            pass.maxAltitudeDeg
        }

        viewportFlow.update { vp ->
            vp.copy(
                trackedPass = pass,
                locateTargetId = satObjId,
                inspectedObjectId = null,
                manualAzimuthDeg = if (!vp.isSensorTracking) targetAz else vp.manualAzimuthDeg,
                manualAltitudeDeg = if (!vp.isSensorTracking) targetAlt.coerceIn(-10.0, 88.0) else vp.manualAltitudeDeg
            )
        }
    }

    fun clearLocateAndTrack() {
        viewportFlow.update { it.copy(locateTargetId = null, trackedPass = null) }
    }

    fun hasAnyLocationPermission(): Boolean = locationRepo.hasAnyLocationPermission()

    fun startSensorsAndPositioning() {
        runCatching { orientationTracker.start() }
            .onFailure { Log.e("SkyViewModel", "Failed to start orientation tracker", it) }
        if (!hasAutoEnabledSensors) {
            hasAutoEnabledSensors = true
            if (orientationTracker.orientation.value.sensorAvailable) {
                viewportFlow.update { it.copy(isSensorTracking = true) }
            }
        }
        runCatching { deadReckoningTracker.start() }
            .onFailure { Log.e("SkyViewModel", "Failed to start dead reckoning tracker", it) }
        runCatching { locationRepo.startHybridUpdates() }
            .onFailure { Log.e("SkyViewModel", "Failed to start hybrid location updates", it) }
    }

    fun stopSensorsAndPositioning() {
        runCatching { orientationTracker.stop() }
        runCatching { deadReckoningTracker.stop() }
        runCatching { locationRepo.stopHybridUpdates() }
    }

    fun onLocationPermissionResult() {
        locationRepo.refreshEnvironmentSignals()
        if (locationRepo.hasAnyLocationPermission()) {
            locationRepo.startHybridUpdates()
            viewModelScope.launch {
                prefsRepo.setAutoDetectLocation(true)
                locationRepo.fetchImmediateStandingLocation()
            }
        }
    }

    fun enableAutoStandingLocation() {
        viewModelScope.launch {
            prefsRepo.setAutoDetectLocation(true)
            locationRepo.startHybridUpdates()
            locationRepo.fetchImmediateStandingLocation()
        }
    }

    fun selectPresetLocation(locationId: String) {
        viewModelScope.launch {
            prefsRepo.setPresetLocationId(locationId)
        }
    }

    fun resetDeadReckoning() {
        deadReckoningTracker.resetOrigin()
        if (locationRepo.hasAnyLocationPermission()) {
            viewModelScope.launch {
                locationRepo.fetchImmediateStandingLocation()
            }
        }
    }

    fun setArCameraActive(active: Boolean) {
        viewportFlow.update {
            it.copy(
                isArCameraActive = active,
                isSensorTracking = if (active && orientationTracker.orientation.value.sensorAvailable) true else it.isSensorTracking
            )
        }
    }

    fun setFullscreen(fullscreen: Boolean) {
        viewportFlow.update { it.copy(isFullscreen = fullscreen) }
    }

    fun toggleFullscreen() {
        viewportFlow.update { it.copy(isFullscreen = !it.isFullscreen) }
    }

    fun toggleSensorTracking() {
        val current = uiState.value
        if (!current.sensorAvailable) return
        viewportFlow.update {
            if (it.isSensorTracking) {
                it.copy(
                    isSensorTracking = false,
                    manualAzimuthDeg = current.viewAzimuthDeg,
                    manualAltitudeDeg = current.viewAltitudeDeg
                )
            } else {
                it.copy(isSensorTracking = true)
            }
        }
    }

    fun panView(deltaAzDeg: Double, deltaAltDeg: Double) {
        viewportFlow.update { vp ->
            val currentAz = if (vp.isSensorTracking) uiState.value.viewAzimuthDeg else vp.manualAzimuthDeg
            val currentAlt = if (vp.isSensorTracking) uiState.value.viewAltitudeDeg else vp.manualAltitudeDeg
            vp.copy(
                isSensorTracking = false,
                manualAzimuthDeg = AstroMath.normalizeDegrees(currentAz + deltaAzDeg),
                manualAltitudeDeg = (currentAlt + deltaAltDeg).coerceIn(-25.0, 89.5)
            )
        }
    }

    fun zoomFov(scaleFactor: Float) {
        viewportFlow.update { vp ->
            val nextFov = (vp.fovVerticalDeg / scaleFactor).coerceIn(22.0, 85.0)
            vp.copy(fovVerticalDeg = nextFov)
        }
    }

    fun resetFov() {
        viewportFlow.update { it.copy(fovVerticalDeg = 58.0) }
    }

    fun setTimeOffsetMinutes(offsetMinutes: Long) {
        timeOffsetMinutesFlow.value = offsetMinutes
    }

    fun resetTimeToNow() {
        timeOffsetMinutesFlow.value = 0L
        clockEpochFlow.value = System.currentTimeMillis()
    }

    fun toggleTimeScrubber() {
        viewportFlow.update { it.copy(isTimeScrubberOpen = !it.isTimeScrubberOpen) }
    }

    fun setSettingsSheetOpen(open: Boolean) {
        if (open) {
            locationRepo.refreshEnvironmentSignals()
        }
        viewportFlow.update { it.copy(isSettingsSheetOpen = open) }
    }

    fun inspectObject(objectId: String?) {
        viewportFlow.update { it.copy(inspectedObjectId = objectId) }
    }

    fun locateObject(objectId: String?) {
        viewportFlow.update { vp ->
            val target = objectId?.let { uiState.value.snapshot.objectById[it] }
            if (target != null && !vp.isSensorTracking) {
                vp.copy(
                    locateTargetId = objectId,
                    trackedPass = if (objectId.startsWith("sat_")) vp.trackedPass else null,
                    inspectedObjectId = null,
                    manualAzimuthDeg = target.azimuthDeg,
                    manualAltitudeDeg = target.altitudeDeg.coerceIn(-20.0, 88.0)
                )
            } else {
                vp.copy(
                    locateTargetId = objectId,
                    trackedPass = if (objectId?.startsWith("sat_") == true) vp.trackedPass else null,
                    inspectedObjectId = null
                )
            }
        }
    }

    fun updateSearchQuery(query: String) {
        viewportFlow.update { it.copy(searchQuery = query) }
    }

    fun selectCatalogCategory(category: CelestialCategory?) {
        viewportFlow.update { it.copy(selectedCatalogCategory = category) }
    }

    fun onPhotoCaptured(photo: CapturedSkyPhoto) {
        viewportFlow.update { it.copy(lastCapturedPhoto = photo, captureErrorMessage = null) }
    }

    fun onPhotoCaptureFailed(message: String) {
        viewportFlow.update { it.copy(captureErrorMessage = message, lastCapturedPhoto = null) }
    }

    fun dismissCaptureBanner() {
        viewportFlow.update { it.copy(lastCapturedPhoto = null, captureErrorMessage = null) }
    }

    fun toggleNightVision() {
        val next = !uiState.value.settings.nightVisionMode
        viewModelScope.launch { prefsRepo.setNightVision(next) }
    }

    fun setShowConstellationLines(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setShowConstellationLines(enabled) }
    }

    fun setShowConstellationLabels(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setShowConstellationLabels(enabled) }
    }

    fun setShowDeepSky(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setShowDeepSky(enabled) }
    }

    fun setShowGrid(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setShowGrid(enabled) }
    }

    fun setShowEcliptic(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setShowEcliptic(enabled) }
    }

    private fun findCenterTarget(
        snapshot: SkySnapshot,
        viewAz: Double,
        viewAlt: Double,
        settings: ObservatorySettings
    ): ProjectedCelestialObject? {
        val viewForward = AstroMath.horizontalToUnitVector(viewAz, viewAlt)
        val minCosThreshold = 0.99144486 // cos(7.5 deg)
        var best: ProjectedCelestialObject? = null
        var bestDist = 7.5
        for (obj in snapshot.allObjects) {
            if (obj.category == CelestialCategory.CONSTELLATION) continue
            if (obj.category == CelestialCategory.DEEP_SKY && !settings.showDeepSky) continue
            val dot = viewForward[0] * obj.unitX + viewForward[1] * obj.unitY + viewForward[2] * obj.unitZ
            if (dot < minCosThreshold) continue
            val sep = AstroMath.angularSeparationUnitDeg(viewForward, obj.unitX, obj.unitY, obj.unitZ)
            val priorityBonus = when (obj.category) {
                CelestialCategory.PLANET, CelestialCategory.SUN_MOON -> 0.65
                CelestialCategory.SATELLITE -> 0.72
                else -> 1.0
            }
            val score = sep * priorityBonus
            if (sep <= 7.5 && score < bestDist) {
                bestDist = score
                best = obj
            }
        }
        return best
    }

    private fun createInitialSnapshot(): SkySnapshot {
        val defaultObserver = SkyEngine.presetLocations.first()
        val now = System.currentTimeMillis()
        return runCatching {
            SkyEngine.computeSnapshot(defaultObserver, now)
        }.getOrElse { err ->
            Log.e("SkyViewModel", "Fallback initial snapshot due to computation failure", err)
            SkySnapshot(
                epochMillis = now,
                julianDate = AstroMath.toJulianDate(now),
                lstHours = 0.0,
                observer = defaultObserver,
                moonPhase = com.example.astronomy.MoonPhaseInfo(50, "First Quarter", 7.4, 90.0),
                allObjects = emptyList(),
                constellations = emptyList(),
                eclipticPoints = emptyList()
            )
        }
    }

    private data class SkyComputationBundle(
        val snapshot: SkySnapshot,
        val settings: ObservatorySettings,
        val offsetMin: Long,
        val telemetry: PositioningTelemetry,
        val pending: Boolean,
        val satFeed: SatelliteFeedState
    )

    companion object {
        fun provideFactory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(SkyViewModel::class.java)) {
                        return SkyViewModel(application) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
    }
}
