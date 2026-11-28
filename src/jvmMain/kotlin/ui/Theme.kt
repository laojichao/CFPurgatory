package ui

import androidx.compose.material.MaterialTheme
import androidx.compose.material.darkColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/****
 *** author：lao
 *** package：ui
 *** project：CFPurgatory
 *** name：Theme
 *** desc：深色电竞风格主题：集中定义颜色令牌(Design Tokens)，
 ***       主界面/弹窗/下拉菜单统一从此取色，禁止散落硬编码
 ***/

/** 设计令牌：暗色游戏工具配色(紫罗兰主色 + 玫红强调)，对比度均满足 4.5:1 */
object PurgatoryColors {
    val Background = Color(0xFF0F0F23)      // 窗口背景
    val Card = Color(0xFF1E1C35)            // 卡片/面板底色
    val CardBorder = Color(0xFF2E2B4E)      // 卡片描边
    val Field = Color(0xFF27273B)           // 输入框/下拉/次级按钮底色
    val Primary = Color(0xFF7C3AED)         // 主操作色(激活按钮等)
    val PrimarySoft = Color(0xFFA78BFA)     // 主色弱化版(文本高亮)
    val TextPrimary = Color(0xFFE2E8F0)     // 主文本
    val TextMuted = Color(0xFF94A3B8)       // 次要文本/标签
    val Success = Color(0xFF34D399)         // 宏开启状态
    val Danger = Color(0xFFEF4444)          // 宏关闭/授权异常状态
    val Warning = Color(0xFFFBBF24)         // 警示提示
}

/** Material 深色调色板：让 EditText/DropdownMenu/AlertDialog 等组件自动适配 */
private val PurgatoryPalette = darkColors(
    primary = PurgatoryColors.Primary,
    primaryVariant = PurgatoryColors.PrimarySoft,
    secondary = PurgatoryColors.PrimarySoft,
    secondaryVariant = PurgatoryColors.PrimarySoft,
    background = PurgatoryColors.Background,
    surface = PurgatoryColors.Card,
    onBackground = PurgatoryColors.TextPrimary,
    onSurface = PurgatoryColors.TextPrimary,
    error = PurgatoryColors.Danger
)

/** 全局深色主题(游戏场景固定深色，不随系统切换) */
@Composable
fun PurgatoryTheme(content: @Composable () -> Unit) {
    MaterialTheme(colors = PurgatoryPalette, content = content)
}
