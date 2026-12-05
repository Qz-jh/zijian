package zijian.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import zijian.app.ui.CardViewModel
import zijian.app.ui.Screen
import zijian.app.ui.screens.EditorScreen
import zijian.app.ui.screens.SettingsScreen
import zijian.app.ui.theme.FontCatalog
import zijian.app.ui.theme.InkBackground
import zijian.app.ui.theme.InkSurface2
import zijian.app.ui.theme.PaperCream
import zijian.app.ui.theme.ZiJianTheme

class MainActivity : ComponentActivity() {

    private val vm: CardViewModel by viewModels()

    /** 合并落盘窗口在退出/切后台时立即补齐。 */
    override fun onStop() {
        super.onStop()
        vm.flushPersist()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // 系统栏全透明：背景由应用自身随（手动/跟随）主题透出，避免主题资源的日/夜 statusBarColor 不跟手
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        setContent {
            val state by vm.uiState.collectAsStateWithLifecycle()
            val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
            val darkTheme = when (state.themeMode) {
                zijian.app.ui.ThemeMode.FOLLOW -> systemDark
                zijian.app.ui.ThemeMode.LIGHT -> false
                zijian.app.ui.ThemeMode.DARK -> true
            }
            val resolver = androidx.compose.ui.platform.LocalFontFamilyResolver.current
            var fontsReady by remember { mutableStateOf(false) }
            // 两个内置字体合计约 16 MB：放到后台线程预热，主线程不再被首次解析卡住。
            LaunchedEffect(Unit) {
                val warmed = runCatching {
                    withContext(Dispatchers.IO) {
                        resolver.preload(FontCatalog.kai)
                        resolver.preload(FontCatalog.display)
                    }
                }.isSuccess
                if (!warmed) {
                    // 后台预热出问题时回落到主线程预载，保证字形仍能就绪
                    runCatching {
                        resolver.preload(FontCatalog.kai)
                        resolver.preload(FontCatalog.display)
                    }
                }
                fontsReady = true
            }
            val view = window.decorView
            androidx.compose.runtime.LaunchedEffect(darkTheme) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
            ZiJianTheme(darkTheme = darkTheme) {
                val snackbarHostState = remember { SnackbarHostState() }
                LaunchedEffect(state.message) {
                    state.message?.let {
                        snackbarHostState.showSnackbar(it)
                        vm.clearMessage()
                    }
                }
                Box(Modifier.fillMaxSize().background(InkBackground)) {
                    androidx.activity.compose.BackHandler(
                        enabled = state.screen == Screen.SETTINGS
                    ) {
                        vm.setScreen(Screen.EDITOR)
                    }
                    when (state.screen) {
                        Screen.EDITOR -> EditorScreen(vm, state, fontsReady)
                        Screen.SETTINGS -> SettingsScreen(vm, state)
                    }
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(16.dp)
                    ) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = InkSurface2,
                            contentColor = PaperCream
                        )
                    }
                }
            }
        }
    }
}