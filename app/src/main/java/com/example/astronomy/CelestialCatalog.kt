package com.example.astronomy

object CelestialCatalog {

    val stars: List<StarRecord> = listOf(
        // ORION
        StarRecord("betelgeuse", "Betelgeuse", "α Ori", "ori", 5.9195, 7.4071, 0.42, SpectralClass.M, 548.0, "Pulsating red supergiant marking Orion's eastern shoulder."),
        StarRecord("rigel", "Rigel", "β Ori", "ori", 5.2423, -8.2016, 0.13, SpectralClass.B, 863.0, "Luminous blue-white supergiant at Orion's western foot."),
        StarRecord("bellatrix", "Bellatrix", "γ Ori", "ori", 5.4188, 6.3497, 1.64, SpectralClass.B, 250.0, "The 'Amazon Star' forming Orion's western shoulder."),
        StarRecord("alnilam", "Alnilam", "ε Ori", "ori", 5.6036, -1.2019, 1.69, SpectralClass.B, 1340.0, "Central jewel of Orion's Belt, a fierce blue supergiant."),
        StarRecord("alnitak", "Alnitak", "ζ Ori", "ori", 5.6793, -1.9426, 1.77, SpectralClass.O, 1260.0, "Easternmost Belt star, glowing adjacent to the Flame and Horsehead nebulae."),
        StarRecord("mintaka", "Mintaka", "δ Ori", "ori", 5.5334, -0.2991, 2.23, SpectralClass.O, 1200.0, "Westernmost Belt star sitting almost directly on the celestial equator."),
        StarRecord("saiph", "Saiph", "κ Ori", "ori", 5.7959, -9.6696, 2.09, SpectralClass.B, 650.0, "Blue supergiant marking Orion's southeastern knee."),

        // URSA MAJOR
        StarRecord("dubhe", "Dubhe", "α UMa", "uma", 11.0621, 61.7510, 1.79, SpectralClass.K, 123.0, "Northern pointer star of the Big Dipper pointing straight toward Polaris."),
        StarRecord("merak", "Merak", "β UMa", "uma", 11.0307, 56.3824, 2.37, SpectralClass.A, 79.0, "Southern pointer star of the Big Dipper bowl."),
        StarRecord("phecda", "Phecda", "γ UMa", "uma", 11.8972, 53.6948, 2.44, SpectralClass.A, 83.0, "Lower-left corner of the Big Dipper bowl."),
        StarRecord("megrez", "Megrez", "δ UMa", "uma", 12.2570, 57.0326, 3.31, SpectralClass.A, 81.0, "Connects the Big Dipper's bowl to its handle."),
        StarRecord("alioth", "Alioth", "ε UMa", "uma", 12.9005, 55.9598, 1.77, SpectralClass.A, 82.0, "Brightest star in Ursa Major, first handle star from the bowl."),
        StarRecord("mizar", "Mizar", "ζ UMa", "uma", 13.3987, 54.9254, 2.04, SpectralClass.A, 83.0, "Famous visual double star paired with Alcor—a classic naked-eye acuity test."),
        StarRecord("alkaid", "Alkaid", "η UMa", "uma", 13.7923, 49.3133, 1.86, SpectralClass.B, 104.0, "Tip of the Big Dipper's handle."),

        // URSA MINOR
        StarRecord("polaris", "Polaris", "α UMi", "umi", 2.5303, 89.2641, 1.98, SpectralClass.F, 433.0, "The North Star; lies within 0.7° of the north celestial pole."),
        StarRecord("kochab", "Kochab", "β UMi", "umi", 14.8451, 74.1555, 2.08, SpectralClass.K, 131.0, "Guardian of the Pole in the Little Dipper's bowl."),
        StarRecord("pherkad", "Pherkad", "γ UMi", "umi", 15.3455, 71.8340, 3.05, SpectralClass.A, 487.0, "Companion Guardian star in the Little Dipper's bowl."),
        StarRecord("yildun", "Yildun", "δ UMi", "umi", 17.5369, 86.5864, 4.36, SpectralClass.A, 172.0, "Handle star of the Little Dipper.", showLabelInSky = false),
        StarRecord("urodelus", "Epsilon UMi", "ε UMi", "umi", 16.7662, 82.0373, 4.23, SpectralClass.G, 300.0, "Handle star of Ursa Minor.", showLabelInSky = false),

        // CASSIOPEIA
        StarRecord("schedar", "Schedar", "α Cas", "cas", 0.6751, 56.5373, 2.23, SpectralClass.K, 228.0, "Orange giant anchoring the W-shape of Cassiopeia."),
        StarRecord("caph", "Caph", "β Cas", "cas", 0.1529, 59.1498, 2.27, SpectralClass.F, 54.7, "Rapidly rotating white giant on the western wing of Cassiopeia."),
        StarRecord("gamma_cas", "Navi", "γ Cas", "cas", 0.9451, 60.7167, 2.47, SpectralClass.B, 550.0, "Central peak of Cassiopeia's distinctive 'W' asterism."),
        StarRecord("ruchbah", "Ruchbah", "δ Cas", "cas", 1.4303, 60.2353, 2.68, SpectralClass.A, 99.0, "Eclipsing binary forming the fourth vertex of Cassiopeia."),
        StarRecord("segin", "Segin", "ε Cas", "cas", 1.9066, 63.6701, 3.38, SpectralClass.B, 410.0, "Eastern tip of Cassiopeia pointing toward Perseus."),

        // CYGNUS
        StarRecord("deneb", "Deneb", "α Cyg", "cyg", 20.6905, 45.2803, 1.25, SpectralClass.A, 2615.0, "One of the most intrinsically luminous stars known; tail of the Swan and Summer Triangle vertex."),
        StarRecord("sadr", "Sadr", "γ Cyg", "cyg", 20.3705, 40.2567, 2.20, SpectralClass.F, 1800.0, "Heart of the Northern Cross surrounded by rich Milky Way nebulosity."),
        StarRecord("albireo", "Albireo", "β Cyg", "cyg", 19.5121, 27.9597, 3.08, SpectralClass.K, 430.0, "Showpiece gold-and-sapphire double star in small telescopes, beak of Cygnus."),
        StarRecord("gienah_cyg", "Gienah", "ε Cyg", "cyg", 20.7702, 33.9703, 2.46, SpectralClass.K, 72.0, "Eastern wing of Cygnus the Swan."),
        StarRecord("fawaris", "Delta Cygni", "δ Cyg", "cyg", 19.7495, 45.1308, 2.87, SpectralClass.B, 165.0, "Western wing of the Northern Cross."),

        // LYRA
        StarRecord("vega", "Vega", "α Lyr", "lyr", 18.6156, 38.7837, 0.03, SpectralClass.A, 25.0, "Fifth-brightest star in the night sky and anchor of the Summer Triangle."),
        StarRecord("sheliak", "Sheliak", "β Lyr", "lyr", 18.8347, 33.3627, 3.45, SpectralClass.B, 960.0, "Famous eclipsing binary whose brightness shifts over a 13-day cycle."),
        StarRecord("sulafat", "Sulafat", "γ Lyr", "lyr", 18.9824, 32.6896, 3.24, SpectralClass.B, 620.0, "Frames the Ring Nebula (M57) together with Sheliak."),
        StarRecord("eps_lyr", "Double Double", "ε Lyr", "lyr", 18.7390, 39.6700, 4.67, SpectralClass.A, 162.0, "Quadruple star system resolvable into two pairs in modest telescopes.", showLabelInSky = false),

        // AQUILA
        StarRecord("altair", "Altair", "α Aql", "aql", 19.8464, 8.8683, 0.77, SpectralClass.A, 16.7, "Nearby fast-spinning white star completing the Summer Triangle."),
        StarRecord("tarazed", "Tarazed", "γ Aql", "aql", 19.7710, 10.6133, 2.72, SpectralClass.K, 395.0, "Golden supergiant flanking Altair."),
        StarRecord("alshain", "Alshain", "β Aql", "aql", 19.9219, 6.4068, 3.71, SpectralClass.G, 44.7, "Subgiant companion flanking Altair on the opposite side."),
        StarRecord("okab", "Zeta Aquilae", "ζ Aql", "aql", 19.0902, 13.8635, 2.99, SpectralClass.A, 83.0, "Wing star of Aquila the Eagle.", showLabelInSky = false),

        // TAURUS
        StarRecord("aldebaran", "Aldebaran", "α Tau", "tau", 4.5987, 16.5093, 0.86, SpectralClass.K, 65.3, "Fiery orange Eye of Taurus glowing in the foreground of the Hyades cluster."),
        StarRecord("elnath", "Elnath", "β Tau", "tau", 5.4382, 28.6075, 1.65, SpectralClass.B, 134.0, "Northern horn tip of Taurus shared on the border with Auriga."),
        StarRecord("tianguan", "Zeta Tauri", "ζ Tau", "tau", 5.6274, 21.1425, 3.00, SpectralClass.B, 440.0, "Southern horn tip of Taurus adjacent to the Crab Nebula (M1)."),
        StarRecord("ain", "Ain", "ε Tau", "tau", 4.4777, 19.1804, 3.53, SpectralClass.K, 147.0, "Orange giant in the V-shaped Hyades cluster.", showLabelInSky = false),
        StarRecord("hyadum1", "Gamma Tauri", "γ Tau", "tau", 4.3299, 15.6276, 3.65, SpectralClass.K, 154.0, "Apex star of the Hyades V.", showLabelInSky = false),

        // GEMINI
        StarRecord("pollux", "Pollux", "β Gem", "gem", 7.7553, 28.0262, 1.14, SpectralClass.K, 33.8, "Brighter orange-tinted twin of Gemini, hosting a confirmed exoplanet."),
        StarRecord("castor", "Castor", "α Gem", "gem", 7.5767, 31.8883, 1.58, SpectralClass.A, 51.0, "Sextuple star system forming the northern twin of Gemini."),
        StarRecord("alhena", "Alhena", "γ Gem", "gem", 6.6285, 16.3993, 1.93, SpectralClass.A, 109.0, "Foot of Pollux gleaming near the Milky Way plane."),
        StarRecord("wasat", "Wasat", "δ Gem", "gem", 7.3355, 21.9823, 3.53, SpectralClass.F, 60.0, "Mid-body star of Gemini near the ecliptic.", showLabelInSky = false),
        StarRecord("tejat", "Tejat", "μ Gem", "gem", 6.3827, 22.5136, 2.88, SpectralClass.M, 232.0, "Red giant at Castor's foot.", showLabelInSky = false),

        // LEO
        StarRecord("regulus", "Regulus", "α Leo", "leo", 10.1395, 11.9672, 1.35, SpectralClass.B, 79.3, "Heart of the Lion sitting squarely on the ecliptic."),
        StarRecord("denebola", "Denebola", "β Leo", "leo", 11.8177, 14.5721, 2.14, SpectralClass.A, 35.9, "Tail of Leo the Lion."),
        StarRecord("algieba", "Algieba", "γ Leo", "leo", 10.3329, 19.8415, 2.28, SpectralClass.K, 130.0, "Stunning golden double star in the Sickle of Leo."),
        StarRecord("zosma", "Zosma", "δ Leo", "leo", 11.2351, 20.5237, 2.56, SpectralClass.A, 58.0, "Hip of Leo the Lion.", showLabelInSky = false),
        StarRecord("rasalas", "Algenubi", "ε Leo", "leo", 9.7642, 23.7743, 2.98, SpectralClass.G, 247.0, "Head of the Sickle of Leo.", showLabelInSky = false),

        // CANIS MAJOR
        StarRecord("sirius", "Sirius", "α CMa", "cma", 6.7525, -16.7161, -1.46, SpectralClass.A, 8.6, "Brightest star in Earth's night sky, blazing blue-white beneath Orion."),
        StarRecord("adhara", "Adhara", "ε CMa", "cma", 6.9771, -28.9721, 1.50, SpectralClass.B, 430.0, "Intensely luminous UV beacon in the hind legs of Canis Major."),
        StarRecord("wezen", "Wezen", "δ CMa", "cma", 7.1399, -26.3932, 1.84, SpectralClass.F, 1600.0, "Yellow-white supergiant in Canis Major."),
        StarRecord("mirzam", "Mirzam", "β CMa", "cma", 6.3783, -17.9559, 1.98, SpectralClass.B, 490.0, "The 'Announcer' rising just ahead of Sirius."),
        StarRecord("aludra", "Aludra", "η CMa", "cma", 7.4015, -29.3031, 2.45, SpectralClass.B, 2000.0, "Tail star of Canis Major.", showLabelInSky = false),

        // AURIGA
        StarRecord("capella", "Capella", "α Aur", "aur", 5.2782, 45.9980, 0.08, SpectralClass.G, 42.9, "Sixth-brightest star in the sky; a close pair of golden giant stars."),
        StarRecord("menkalinan", "Menkalinan", "β Aur", "aur", 5.9921, 44.9474, 1.90, SpectralClass.A, 81.0, "Eastern shoulder of Auriga."),
        StarRecord("mahasim", "Mahasim", "θ Aur", "aur", 5.9951, 37.2126, 2.62, SpectralClass.A, 166.0, "Vertex of Auriga's pentagon.", showLabelInSky = false),
        StarRecord("hassaleh", "Hassaleh", "ι Aur", "aur", 4.9499, 33.1661, 2.69, SpectralClass.K, 490.0, "Southwestern vertex of Auriga.", showLabelInSky = false),

        // BOOTES
        StarRecord("arcturus", "Arcturus", "α Boo", "boo", 14.2610, 19.1824, -0.05, SpectralClass.K, 36.7, "Brightest star in the northern celestial hemisphere; follow the Big Dipper's handle arc to find it."),
        StarRecord("izar", "Izar", "ε Boo", "boo", 14.7498, 27.0742, 2.37, SpectralClass.K, 203.0, "Celebrated colorful double star ('Pulcherrima')."),
        StarRecord("muphrid", "Muphrid", "η Boo", "boo", 13.9114, 18.3977, 2.68, SpectralClass.G, 37.0, "Subgiant beside Arcturus.", showLabelInSky = false),
        StarRecord("seginus", "Seginus", "γ Boo", "boo", 14.5347, 38.3083, 3.03, SpectralClass.A, 86.0, "Shoulder of Boötes the Herdsman.", showLabelInSky = false),
        StarRecord("nekkar", "Nekkar", "β Boo", "boo", 15.0322, 40.3906, 3.50, SpectralClass.G, 219.0, "Head of Boötes.", showLabelInSky = false),

        // VIRGO
        StarRecord("spica", "Spica", "α Vir", "vir", 13.4199, -11.1613, 0.97, SpectralClass.B, 250.0, "Blazing blue binary star marking the wheat sheaf of Virgo."),
        StarRecord("porrima", "Porrima", "γ Vir", "vir", 12.6942, -1.4494, 2.74, SpectralClass.F, 38.1, "Famous twin binary star near the celestial equator."),
        StarRecord("vindemiatrix", "Vindemiatrix", "ε Vir", "vir", 13.0363, 10.9591, 2.83, SpectralClass.G, 110.0, "The 'Grape Gatherer' bordering the Coma-Virgo galaxy cluster."),
        StarRecord("zaniah", "Zaniah", "η Vir", "vir", 12.3318, -0.6668, 3.89, SpectralClass.A, 250.0, "Triple star near the autumn equinox point.", showLabelInSky = false),

        // SCORPIUS
        StarRecord("antares", "Antares", "α Sco", "sco", 16.4901, -26.4320, 0.96, SpectralClass.M, 550.0, "'Rival of Mars'—an immense red supergiant at the heart of Scorpius."),
        StarRecord("shaula", "Shaula", "λ Sco", "sco", 17.5601, -37.1038, 1.63, SpectralClass.B, 570.0, "Stinger tip of the Scorpion's tail gleaming in the Milky Way."),
        StarRecord("sargas", "Sargas", "θ Sco", "sco", 17.6220, -42.9978, 1.87, SpectralClass.F, 300.0, "Southern curve of the Scorpion's tail."),
        StarRecord("dschubba", "Dschubba", "δ Sco", "sco", 16.0055, -22.6217, 2.32, SpectralClass.B, 440.0, "Forehead of Scorpius."),
        StarRecord("graffias", "Acrab", "β Sco", "sco", 16.0906, -19.8054, 2.62, SpectralClass.B, 404.0, "Northern claw/brow star—a crisp double in small scopes."),
        StarRecord("larawag", "Epsilon Sco", "ε Sco", "sco", 16.8361, -34.2932, 2.29, SpectralClass.K, 63.7, "Mid-body star of Scorpius.", showLabelInSky = false),

        // SAGITTARIUS
        StarRecord("kaus_australis", "Kaus Australis", "ε Sgr", "sgr", 18.4029, -34.3846, 1.85, SpectralClass.B, 143.0, "Base of the Sagittarius Teapot bow."),
        StarRecord("nunki", "Nunki", "σ Sgr", "sgr", 18.9211, -26.2967, 2.02, SpectralClass.B, 228.0, "Handle of the Teapot asterism."),
        StarRecord("ascella", "Ascella", "ζ Sgr", "sgr", 19.0434, -29.8801, 2.59, SpectralClass.A, 88.0, "Bottom-left corner of the Teapot handle.", showLabelInSky = false),
        StarRecord("kaus_media", "Kaus Media", "δ Sgr", "sgr", 18.3499, -29.8281, 2.70, SpectralClass.K, 348.0, "Center of the Teapot's bow.", showLabelInSky = false),
        StarRecord("alnasl", "Alnasl", "γ Sgr", "sgr", 18.0968, -30.4241, 2.99, SpectralClass.K, 97.0, "Spout of the Teapot pointing straight toward the Galactic Center."),

        // PEGASUS & ANDROMEDA
        StarRecord("markab", "Markab", "α Peg", "peg", 23.0793, 15.2053, 2.49, SpectralClass.A, 133.0, "Southwestern corner of the Great Square of Pegasus."),
        StarRecord("scheat", "Scheat", "β Peg", "peg", 23.0629, 28.0828, 2.42, SpectralClass.M, 196.0, "Northwestern corner of the Great Square; a cool red giant."),
        StarRecord("algenib", "Algenib", "γ Peg", "peg", 0.2206, 15.1836, 2.83, SpectralClass.B, 390.0, "Southeastern corner of the Great Square."),
        StarRecord("enif", "Enif", "ε Peg", "peg", 21.7364, 9.8750, 2.39, SpectralClass.K, 690.0, "Nose of Pegasus leading toward globular cluster M15."),
        StarRecord("alpheratz", "Alpheratz", "α And", "and", 0.1398, 29.0904, 2.06, SpectralClass.B, 97.0, "Northeastern corner of the Great Square, marking Andromeda's head."),
        StarRecord("mirach", "Mirach", "β And", "and", 1.1622, 35.6206, 2.05, SpectralClass.M, 197.0, "Golden signpost guiding stargazers directly up to the Andromeda Galaxy (M31)."),
        StarRecord("almach", "Almach", "γ And", "and", 2.0650, 42.3297, 2.17, SpectralClass.K, 355.0, "Gorgeous amber-and-blue double star at Andromeda's foot."),

        // PERSEUS
        StarRecord("mirfak", "Mirfak", "α Per", "per", 3.4054, 49.8612, 1.79, SpectralClass.F, 510.0, "Yellow-white supergiant anchoring the Alpha Persei open cluster."),
        StarRecord("algol", "Algol", "β Per", "per", 3.1361, 40.9556, 2.12, SpectralClass.B, 90.0, "The 'Demon Star'—eclipsing binary dimming noticeably every 2.87 days."),
        StarRecord("atik", "Zeta Persei", "ζ Per", "per", 3.9022, 31.8836, 2.85, SpectralClass.B, 750.0, "Southern leg of Perseus.", showLabelInSky = false),

        // SOUTHERN HEMISPHERE STARS (CRUX, CENTAURUS, CARINA, PISCIS AUSTRINUS)
        StarRecord("acrux", "Acrux", "α Cru", "cru", 12.4433, -63.0991, 0.76, SpectralClass.B, 320.0, "Brightest star of the Southern Cross, pointing toward the south celestial pole."),
        StarRecord("mimosa", "Mimosa", "β Cru", "cru", 12.7953, -59.6888, 1.25, SpectralClass.B, 280.0, "Eastern arm of the Southern Cross beside the Jewel Box cluster."),
        StarRecord("gacrux", "Gacrux", "γ Cru", "cru", 12.5194, -57.1132, 1.63, SpectralClass.M, 88.6, "Red giant crowning the top of the Southern Cross."),
        StarRecord("imai", "Delta Crucis", "δ Cru", "cru", 12.2524, -58.7489, 2.79, SpectralClass.B, 345.0, "Western arm of the Southern Cross."),
        StarRecord("rigil_kent", "Alpha Centauri", "α Cen", "cen", 14.6601, -60.8340, -0.01, SpectralClass.G, 4.37, "Closest bright star system to Earth—a solar twin and pointer to Crux."),
        StarRecord("hadar", "Hadar", "β Cen", "cen", 14.0637, -60.3730, 0.61, SpectralClass.B, 390.0, "Inner Southern Pointer star paired with Alpha Centauri."),
        StarRecord("menkent", "Menkent", "θ Cen", "cen", 14.1114, -36.3700, 2.06, SpectralClass.K, 58.8, "Shoulder of Centaurus.", showLabelInSky = false),
        StarRecord("canopus", "Canopus", "α Car", "car", 6.3992, -52.6957, -0.74, SpectralClass.A, 310.0, "Second-brightest star in the entire night sky, luminous navigational beacon of the south."),
        StarRecord("achernar", "Achernar", "α Eri", "eri", 1.6286, -57.2367, 0.46, SpectralClass.B, 139.0, "Flattened, ultra-rapidly spinning star at the southern end of Eridanus."),
        StarRecord("fomalhaut", "Fomalhaut", "α PsA", "psa", 22.9608, -29.6222, 1.16, SpectralClass.A, 25.1, "Solitary autumn star of the southern sky ringed by a dusty debris disk.")
    )

    val starById: Map<String, StarRecord> = stars.associateBy { it.id }

    val constellations: List<ConstellationRecord> = listOf(
        ConstellationRecord(
            id = "ori", name = "Orion", genitive = "Orionis", abbreviation = "Ori",
            bestSeason = "Winter (Dec–Feb)",
            mythology = "The Celestial Hunter striding across the celestial equator with his three-star Belt and glowing Nebula sword.",
            centerRaHours = 5.55, centerDecDeg = -1.5,
            edges = listOf(
                "betelgeuse" to "bellatrix",
                "betelgeuse" to "alnitak",
                "bellatrix" to "mintaka",
                "mintaka" to "alnilam",
                "alnilam" to "alnitak",
                "alnitak" to "saiph",
                "mintaka" to "rigel",
                "saiph" to "rigel"
            )
        ),
        ConstellationRecord(
            id = "uma", name = "Ursa Major", genitive = "Ursae Majoris", abbreviation = "UMa",
            bestSeason = "Spring (Mar–May)",
            mythology = "The Great Bear containing the iconic Big Dipper asterism whose front two bowl stars point directly to Polaris.",
            centerRaHours = 12.2, centerDecDeg = 56.0,
            edges = listOf(
                "dubhe" to "merak",
                "merak" to "phecda",
                "phecda" to "megrez",
                "megrez" to "dubhe",
                "megrez" to "alioth",
                "alioth" to "mizar",
                "mizar" to "alkaid"
            )
        ),
        ConstellationRecord(
            id = "umi", name = "Ursa Minor", genitive = "Ursae Minoris", abbreviation = "UMi",
            bestSeason = "Year-round (North)",
            mythology = "The Little Bear anchored by Polaris, the North Star, around which the northern sky appears to wheel.",
            centerRaHours = 14.5, centerDecDeg = 80.0,
            edges = listOf(
                "polaris" to "yildun",
                "yildun" to "urodelus",
                "urodelus" to "kochab",
                "kochab" to "pherkad",
                "pherkad" to "urodelus"
            )
        ),
        ConstellationRecord(
            id = "cas", name = "Cassiopeia", genitive = "Cassiopeiae", abbreviation = "Cas",
            bestSeason = "Autumn (Oct–Dec)",
            mythology = "The Queen of Aethiopia, instantly recognizable by her luminous 'W' or 'M' crown set inside the Milky Way.",
            centerRaHours = 1.0, centerDecDeg = 60.0,
            edges = listOf(
                "caph" to "schedar",
                "schedar" to "gamma_cas",
                "gamma_cas" to "ruchbah",
                "ruchbah" to "segin"
            )
        ),
        ConstellationRecord(
            id = "cyg", name = "Cygnus", genitive = "Cygni", abbreviation = "Cyg",
            bestSeason = "Summer (Jul–Sep)",
            mythology = "The Swan soaring southward down the Milky Way, forming the Northern Cross with Deneb at its tail.",
            centerRaHours = 20.2, centerDecDeg = 39.0,
            edges = listOf(
                "deneb" to "sadr",
                "sadr" to "albireo",
                "fawaris" to "sadr",
                "sadr" to "gienah_cyg"
            )
        ),
        ConstellationRecord(
            id = "lyr", name = "Lyra", genitive = "Lyrae", abbreviation = "Lyr",
            bestSeason = "Summer (Jul–Sep)",
            mythology = "The celestial harp of Orpheus, crowned by Vega and cradling the Ring Nebula between Sheliak and Sulafat.",
            centerRaHours = 18.8, centerDecDeg = 36.0,
            edges = listOf(
                "vega" to "eps_lyr",
                "vega" to "sheliak",
                "sheliak" to "sulafat",
                "sulafat" to "eps_lyr"
            )
        ),
        ConstellationRecord(
            id = "aql", name = "Aquila", genitive = "Aquilae", abbreviation = "Aql",
            bestSeason = "Summer (Jul–Sep)",
            mythology = "The Eagle bearing Zeus's thunderbolts, led by bright Altair flanked symmetrically by Tarazed and Alshain.",
            centerRaHours = 19.7, centerDecDeg = 9.5,
            edges = listOf(
                "tarazed" to "altair",
                "altair" to "alshain",
                "tarazed" to "okab"
            )
        ),
        ConstellationRecord(
            id = "tau", name = "Taurus", genitive = "Tauri", abbreviation = "Tau",
            bestSeason = "Winter (Dec–Feb)",
            mythology = "The Charging Bull featuring the V-shaped Hyades face, orange Aldebaran, and the shimmering Pleiades on its shoulder.",
            centerRaHours = 4.9, centerDecDeg = 19.5,
            edges = listOf(
                "elnath" to "ain",
                "ain" to "hyadum1",
                "hyadum1" to "aldebaran",
                "aldebaran" to "tianguan"
            )
        ),
        ConstellationRecord(
            id = "gem", name = "Gemini", genitive = "Geminorum", abbreviation = "Gem",
            bestSeason = "Winter (Jan–Mar)",
            mythology = "The Twins Castor and Pollux standing side by side above Orion along the winter Milky Way.",
            centerRaHours = 7.1, centerDecDeg = 24.0,
            edges = listOf(
                "castor" to "pollux",
                "castor" to "tejat",
                "pollux" to "wasat",
                "wasat" to "alhena"
            )
        ),
        ConstellationRecord(
            id = "leo", name = "Leo", genitive = "Leonis", abbreviation = "Leo",
            bestSeason = "Spring (Mar–May)",
            mythology = "The Nemean Lion heralded by the backwards question-mark Sickle curving down to royal Regulus.",
            centerRaHours = 10.6, centerDecDeg = 17.0,
            edges = listOf(
                "rasalas" to "algieba",
                "algieba" to "regulus",
                "algieba" to "zosma",
                "zosma" to "denebola",
                "regulus" to "zosma"
            )
        ),
        ConstellationRecord(
            id = "cma", name = "Canis Major", genitive = "Canis Majoris", abbreviation = "CMa",
            bestSeason = "Winter (Jan–Feb)",
            mythology = "Orion's Great Dog led by dazzling Sirius, the brightest star in the night sky.",
            centerRaHours = 6.9, centerDecDeg = -22.5,
            edges = listOf(
                "mirzam" to "sirius",
                "sirius" to "wezen",
                "wezen" to "adhara",
                "wezen" to "aludra"
            )
        ),
        ConstellationRecord(
            id = "aur", name = "Auriga", genitive = "Aurigae", abbreviation = "Aur",
            bestSeason = "Winter (Dec–Feb)",
            mythology = "The Charioteer carrying golden Capella and three bright Messier open clusters overhead in northern winter.",
            centerRaHours = 5.6, centerDecDeg = 40.5,
            edges = listOf(
                "capella" to "menkalinan",
                "menkalinan" to "mahasim",
                "mahasim" to "elnath",
                "elnath" to "hassaleh",
                "hassaleh" to "capella"
            )
        ),
        ConstellationRecord(
            id = "boo", name = "Boötes", genitive = "Boötis", abbreviation = "Boo",
            bestSeason = "Spring (May–Jul)",
            mythology = "The Herdsman driving the Bears around the pole, kite-shaped and anchored by luminous orange Arcturus.",
            centerRaHours = 14.5, centerDecDeg = 29.0,
            edges = listOf(
                "arcturus" to "muphrid",
                "arcturus" to "izar",
                "izar" to "nekkar",
                "nekkar" to "seginus",
                "seginus" to "arcturus"
            )
        ),
        ConstellationRecord(
            id = "vir", name = "Virgo", genitive = "Virginis", abbreviation = "Vir",
            bestSeason = "Spring (Apr–Jun)",
            mythology = "Harvester goddess of the zodiac holding bright Spica and cradling the vast Virgo Galaxy Cluster.",
            centerRaHours = 12.9, centerDecDeg = -1.0,
            edges = listOf(
                "vindemiatrix" to "porrima",
                "porrima" to "zaniah",
                "porrima" to "spica"
            )
        ),
        ConstellationRecord(
            id = "sco", name = "Scorpius", genitive = "Scorpii", abbreviation = "Sco",
            bestSeason = "Summer (Jun–Aug)",
            mythology = "Majestic summer zodiac scorpion curving from fiery red Antares down to the Milky Way stinger Shaula.",
            centerRaHours = 16.8, centerDecDeg = -31.0,
            edges = listOf(
                "graffias" to "dschubba",
                "dschubba" to "antares",
                "antares" to "larawag",
                "larawag" to "sargas",
                "sargas" to "shaula"
            )
        ),
        ConstellationRecord(
            id = "sgr", name = "Sagittarius", genitive = "Sagittarii", abbreviation = "Sgr",
            bestSeason = "Summer (Jul–Sep)",
            mythology = "The Centaur Archer whose 'Teapot' spout points directly toward the dense core of our Milky Way galaxy.",
            centerRaHours = 18.6, centerDecDeg = -30.0,
            edges = listOf(
                "alnasl" to "kaus_media",
                "kaus_media" to "kaus_australis",
                "kaus_australis" to "ascella",
                "ascella" to "nunki",
                "nunki" to "kaus_media"
            )
        ),
        ConstellationRecord(
            id = "peg", name = "Pegasus", genitive = "Pegasi", abbreviation = "Peg",
            bestSeason = "Autumn (Sep–Nov)",
            mythology = "The Winged Horse soaring across autumn skies, defined by the unmistakable Great Square asterism.",
            centerRaHours = 23.0, centerDecDeg = 20.0,
            edges = listOf(
                "scheat" to "markab",
                "markab" to "algenib",
                "algenib" to "alpheratz",
                "alpheratz" to "scheat",
                "markab" to "enif"
            )
        ),
        ConstellationRecord(
            id = "and", name = "Andromeda", genitive = "Andromedae", abbreviation = "And",
            bestSeason = "Autumn (Oct–Dec)",
            mythology = "The Chained Princess stretching northeast from the Square of Pegasus, home to our sister spiral galaxy M31.",
            centerRaHours = 1.1, centerDecDeg = 36.0,
            edges = listOf(
                "alpheratz" to "mirach",
                "mirach" to "almach"
            )
        ),
        ConstellationRecord(
            id = "per", name = "Perseus", genitive = "Persei", abbreviation = "Per",
            bestSeason = "Autumn/Winter (Nov–Jan)",
            mythology = "The Hero sweeping through the rich northern Milky Way with eclipsing 'Demon Star' Algol and the Double Cluster.",
            centerRaHours = 3.5, centerDecDeg = 42.0,
            edges = listOf(
                "mirfak" to "algol",
                "algol" to "atik"
            )
        ),
        ConstellationRecord(
            id = "cru", name = "Crux", genitive = "Crucis", abbreviation = "Cru",
            bestSeason = "Southern Autumn (Apr–Jun)",
            mythology = "The iconic Southern Cross—smallest of all 88 constellations, yet the brightest navigational sign of southern skies.",
            centerRaHours = 12.5, centerDecDeg = -60.0,
            edges = listOf(
                "gacrux" to "acrux",
                "imai" to "mimosa"
            )
        ),
        ConstellationRecord(
            id = "cen", name = "Centaurus", genitive = "Centauri", abbreviation = "Cen",
            bestSeason = "Southern Autumn (Apr–Jun)",
            mythology = "The Wise Centaur housing Alpha Centauri, our Sun's nearest stellar neighbor, and colossal Omega Centauri.",
            centerRaHours = 14.3, centerDecDeg = -52.0,
            edges = listOf(
                "rigil_kent" to "hadar",
                "hadar" to "menkent"
            )
        )
    )

    val constellationById: Map<String, ConstellationRecord> = constellations.associateBy { it.id }

    val deepSkyObjects: List<DeepSkyRecord> = listOf(
        DeepSkyRecord(
            id = "dso_m42", catalogCode = "M42", name = "Orion Nebula",
            objectType = "Diffuse Emission Nebula", constellationId = "ori",
            raHours = 5.5881, decDeg = -5.3911, magnitude = 4.0, angularSizeArcmin = 65.0,
            distanceText = "1,344 ly",
            viewingTip = "Visible to the naked eye as a misty patch in Orion's sword; binoculars reveal glowing wings and small scopes resolve the Trapezium."
        ),
        DeepSkyRecord(
            id = "dso_m31", catalogCode = "M31", name = "Andromeda Galaxy",
            objectType = "Spiral Galaxy", constellationId = "and",
            raHours = 0.7123, decDeg = 41.2688, magnitude = 3.4, angularSizeArcmin = 178.0,
            distanceText = "2.54M ly",
            viewingTip = "Most distant object visible to the unaided eye under dark skies. Hop north from Mirach; spans over 5 full-moon widths."
        ),
        DeepSkyRecord(
            id = "dso_m45", catalogCode = "M45", name = "Pleiades",
            objectType = "Open Star Cluster", constellationId = "tau",
            raHours = 3.7914, decDeg = 24.1053, magnitude = 1.6, angularSizeArcmin = 110.0,
            distanceText = "444 ly",
            viewingTip = "The Seven Sisters shimmer like diamond dust in wide-field binoculars. Look for wispy blue reflection nebulosity around Merope."
        ),
        DeepSkyRecord(
            id = "dso_m13", catalogCode = "M13", name = "Hercules Globular Cluster",
            objectType = "Globular Cluster", constellationId = "boo",
            raHours = 16.6949, decDeg = 36.4613, magnitude = 5.8, angularSizeArcmin = 20.0,
            distanceText = "22,200 ly",
            viewingTip = "Over 300,000 ancient stars packed into a sphere; binoculars show a soft glowing ball while 6-inch scopes resolve hundreds of pinpoints."
        ),
        DeepSkyRecord(
            id = "dso_m57", catalogCode = "M57", name = "Ring Nebula",
            objectType = "Planetary Nebula", constellationId = "lyr",
            raHours = 18.8931, decDeg = 33.0292, magnitude = 8.8, angularSizeArcmin = 1.4,
            distanceText = "2,570 ly",
            viewingTip = "Centered halfway between Sheliak and Sulafat in Lyra. Use medium magnification (80x+) in a telescope to reveal its smoke-ring silhouette."
        ),
        DeepSkyRecord(
            id = "dso_m8", catalogCode = "M8", name = "Lagoon Nebula",
            objectType = "Emission Nebula", constellationId = "sgr",
            raHours = 18.0636, decDeg = -24.3867, magnitude = 6.0, angularSizeArcmin = 90.0,
            distanceText = "4,100 ly",
            viewingTip = "Rich star-forming cloud northwest of Sagittarius's Teapot spout; splendid in wide-field binoculars and UHC-filtered scopes."
        ),
        DeepSkyRecord(
            id = "dso_m1", catalogCode = "M1", name = "Crab Nebula",
            objectType = "Supernova Remnant", constellationId = "tau",
            raHours = 5.5755, decDeg = 22.0145, magnitude = 8.4, angularSizeArcmin = 6.0,
            distanceText = "6,500 ly",
            viewingTip = "Expanding debris of the 1054 AD supernova just 1° northwest of Zeta Tauri. Appears as a subtle oval glow in 4-inch+ telescopes."
        ),
        DeepSkyRecord(
            id = "dso_m51", catalogCode = "M51", name = "Whirlpool Galaxy",
            objectType = "Spiral Galaxy", constellationId = "uma",
            raHours = 13.4979, decDeg = 47.1953, magnitude = 8.4, angularSizeArcmin = 11.0,
            distanceText = "31M ly",
            viewingTip = "Wait just below Alkaid at the tip of the Big Dipper handle. Dark skies and 8-inch aperture trace its interacting spiral arms."
        ),
        DeepSkyRecord(
            id = "dso_m27", catalogCode = "M27", name = "Dumbbell Nebula",
            objectType = "Planetary Nebula", constellationId = "cyg",
            raHours = 19.9934, decDeg = 22.7211, magnitude = 7.5, angularSizeArcmin = 8.0,
            distanceText = "1,360 ly",
            viewingTip = "Large, bright hourglass planetary nebula south of Cygnus; easily spotted in 10x50 binoculars as a fuzzy apple-core patch."
        ),
        DeepSkyRecord(
            id = "dso_double_cluster", catalogCode = "NGC 869", name = "Perseus Double Cluster",
            objectType = "Twin Open Clusters", constellationId = "per",
            raHours = 2.3333, decDeg = 57.1333, magnitude = 3.7, angularSizeArcmin = 60.0,
            distanceText = "7,500 ly",
            viewingTip = "Sweep halfway between Cassiopeia's Ruchbah and Mirfak in Perseus for two glittering star-rich clusters side-by-side."
        ),
        DeepSkyRecord(
            id = "dso_omega_cen", catalogCode = "NGC 5139", name = "Omega Centauri",
            objectType = "Globular Cluster", constellationId = "cen",
            raHours = 13.4464, decDeg = -47.4794, magnitude = 3.9, angularSizeArcmin = 36.0,
            distanceText = "17,090 ly",
            viewingTip = "The largest globular cluster orbiting the Milky Way—nearly 10 million stars shining brightly to the naked eye from southern latitudes."
        ),
        DeepSkyRecord(
            id = "dso_m44", catalogCode = "M44", name = "Beehive Cluster",
            objectType = "Open Star Cluster", constellationId = "gem",
            raHours = 8.6733, decDeg = 19.6667, magnitude = 3.7, angularSizeArcmin = 95.0,
            distanceText = "577 ly",
            viewingTip = "Also known as Praesepe between Leo and Gemini; resolves into dozens of twinkling stars in binoculars."
        )
    )
}
