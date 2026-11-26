package com.example

import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
  @Test
  fun skyViewModel_instantiates_via_both_factories() {
    kotlinx.coroutines.Dispatchers.setMain(kotlinx.coroutines.Dispatchers.Unconfined)
    val tmpDir = kotlin.io.path.createTempDirectory("aethersky_test").toFile()
    try {
      val fakeApp = object : android.app.Application() {
        override fun getApplicationContext(): android.content.Context = this
        override fun getFilesDir(): java.io.File = tmpDir
        override fun getSystemService(name: String): Any? = null
        override fun checkPermission(permission: String, pid: Int, uid: Int): Int =
          android.content.pm.PackageManager.PERMISSION_DENIED
      }
      val vmFromReflection = androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory
        .getInstance(fakeApp)
        .create(com.example.ui.SkyViewModel::class.java)
      assertNotNull(vmFromReflection.uiState.value)

      val vmFromFactory = com.example.ui.SkyViewModel
        .provideFactory(fakeApp)
        .create(com.example.ui.SkyViewModel::class.java)
      assertNotNull(vmFromFactory.uiState.value)
    } finally {
      kotlinx.coroutines.Dispatchers.resetMain()
      tmpDir.deleteRecursively()
    }
  }
}
