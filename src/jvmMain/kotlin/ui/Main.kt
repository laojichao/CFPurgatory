package ui

import Macro
import androidx.compose.desktop.ui.tooling.preview.Preview
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyShortcut
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import bean.Config
import bean.Delay
import bean.RxCode
import bean.SysTime
import com.github.kwhat.jnativehook.GlobalScreen
import com.github.kwhat.jnativehook.dispatcher.SwingDispatchService
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.core.ObservableOnSubscribe
import io.reactivex.rxjava3.core.Observer
import io.reactivex.rxjava3.disposables.Disposable
import io.reactivex.rxjava3.schedulers.Schedulers
import listener.MouseListener
import network.TimeService
import org.apache.logging.log4j.LogManager
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import utils.TextUtils
import view.EditText
import java.awt.Desktop
import java.io.IOException
import java.net.URI
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit
import javax.swing.UIManager

var activeDate = 1806716799000L // 授权到期时间戳(ms)
var observer : Observer<Int>? = null // 授权状态观察者(刷新主界面)
var dialogObserver : Observer<Int>? = null // 弹窗观察者(控制对话框显隐)
var disposable : Disposable? = null // Rx订阅句柄
var title = "行囊助手"
var text = "鼠标滚轮按下开启或关闭"
var tips = "侧键炼狱和USP(左键炼狱)"

var warming = "侧键和左键炼狱不共存，只生效一个"
var macro : Macro? = null // 宏引擎实例
var config : Config?= null // 持久化配置
val fileName = "config.json"
val textStyle = TextStyle(
    fontWeight = FontWeight.Normal,
    fontSize = 14.sp,
    letterSpacing = 0.2.sp
)

val logger = LogManager.getLogger("ui/Main.kt.kt")

@Composable
@Preview
/**
 * 主界面：授权状态显示、版本/侧键模式选择、延迟参数编辑。
 * 编辑框仅在永久授权(editEnable)后开放。
 * 视觉采用 PurgatoryTheme 深色电竞主题，所有颜色取自 PurgatoryColors 令牌。
 */
fun App() {
    //剪切板管理器
    val clipboard : ClipboardManager = LocalClipboardManager.current
    var time by remember { mutableStateOf("过期时间：2023-12-31 23:59:59") }
    var editEnable by remember { mutableStateOf(false) }
    var macroEnabled by remember { mutableStateOf(false) }
    val sdf = SimpleDateFormat("yyyy-MM-dd hh:mm:ss", Locale.getDefault())

    //全局对话框
    globalDialog(clipboard)
    macro!!.listener = object : MouseListener {
        override fun mouseEnable(enabled: Boolean) {
            macroEnabled = enabled
        }
    }
    //创建观察者
    observer = object : Observer<Int> {
        override fun onSubscribe(d: Disposable) {
            println("time Observer")
            disposable = d
        }

        override fun onNext(code: Int) {
            logger.info("观察到达 next")
            if (code == RxCode.TEMPORARY_USE) {
                macro!!.timeEnable = true;
                val date = Date(activeDate)
                val formattedDate = sdf.format(date)
                time = "临时版本：" + formattedDate;
            } else if (code == RxCode.LICENSE_INVALID) {
                macro!!.timeEnable = false;
                macro!!.enable = false
                time = "版本已经到期,请联系作者";
            } else if (code == RxCode.PERMANENT_USE) {
                macro!!.timeEnable = true;
                editEnable = true;
                val date = Date(activeDate)
                val formattedDate = sdf.format(date)
                time = "永久版本：" + formattedDate;
            } else if (code == RxCode.LICENSE_ERROR) {
                macro!!.timeEnable = false;
                macro!!.enable = false
                time = "错误的激活码,功能已被禁用"
            } else if (code == RxCode.LICENSE_NOTUSED) {
                macro!!.timeEnable = false;
                macro!!.enable = false
                time = "一机一码，请勿使用别人的机器码";
            }

        }

        override fun onError(e: Throwable) {
            logger.error("time error")
            macro!!.timeEnable = false;
            macro!!.enable = false
            time = "网络错误，请连接网络后再重启";
        }

        override fun onComplete() {
            logger.info("time complete")
        }
    }
    readActiveCode()
    //主页面
    PurgatoryTheme {
        ResizeWidthColumn(
            Modifier.fillMaxSize()
                .background(PurgatoryColors.Background)
                .padding(10.dp),
            true
        ) {

            //状态显示区
            PanelCard {
                Text(text, style = textStyle, color = PurgatoryColors.TextPrimary)
                Text(tips, style = textStyle, color = PurgatoryColors.TextMuted)
                Spacer(Modifier.height(4.dp))
                Text(
                    if (macroEnabled) "宏已开启" else "宏已关闭",
                    style = textStyle,
                    color = if (macroEnabled) PurgatoryColors.Success else PurgatoryColors.Danger
                )
                Text(time, style = textStyle, color = PurgatoryColors.PrimarySoft)
                Text(warming, style = textStyle, color = PurgatoryColors.Warning)
            }

            Spacer(Modifier.height(8.dp))

            //功能选择区
            PanelCard {
                SettingRow("版本模式") {
                    dropDownMenu(
                        initialIndex = config!!.version,
                        items = listOf(
                            "侧键炼狱(侧键前进键)",
                            "左键炼狱改攻击键为K",
                        ),
                        onSelected = {
                            config!!.version = it
                            macro!!.version = it
                            TextUtils.writeConfig(fileName, config!!)
                        })
                }
                Spacer(Modifier.height(4.dp))
                SettingRow("侧键功能") {
                    dropDownMenu(
                        items = listOf(
                            "USP速点(侧键后退键)",
                            "炼狱快刀(侧键后退键)",
                        ),
                        onSelected = {
                            logger.info(it)
                            config!!.xbutton = it
                            macro!!.select = it
                            TextUtils.writeConfig(fileName, config!!)
                        })
                }
            }

            Spacer(Modifier.height(8.dp))

            //自定义输入区
            PanelCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "炼狱延迟：", style = textStyle, color = PurgatoryColors.TextMuted)
                    DelayField(config!!.pStart, editEnable) {
                        config!!.pStart = it
                        macro!!.pDelay.start = it
                        TextUtils.writeConfig(fileName, config!!)
                    }
                    Text(text = " ~ ", style = textStyle, color = PurgatoryColors.TextMuted)
                    DelayField(config!!.pStop, editEnable) {
                        config!!.pStop = it
                        macro!!.pDelay.stop = it
                        TextUtils.writeConfig(fileName, config!!)
                    }
                    Spacer(Modifier.width(12.dp))
                    DelayField(config!!.pBegin, editEnable) {
                        config!!.pBegin = it
                        macro!!.pDelay.begin = it
                        TextUtils.writeConfig(fileName, config!!)
                    }
                    Text(text = " ~ ", style = textStyle, color = PurgatoryColors.TextMuted)
                    DelayField(config!!.pEnd, editEnable) {
                        config!!.pEnd = it
                        macro!!.pDelay.end = it
                        TextUtils.writeConfig(fileName, config!!)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "USP延迟：", style = textStyle, color = PurgatoryColors.TextMuted)
                    DelayField(config!!.uStart, editEnable) {
                        config!!.uStart = it
                        macro!!.uDelay.start = it
                        TextUtils.writeConfig(fileName, config!!)
                    }
                    Text(text = " ~ ", style = textStyle, color = PurgatoryColors.TextMuted)
                    DelayField(config!!.uStop, editEnable) {
                        config!!.uStop = it
                        macro!!.uDelay.stop = it
                        TextUtils.writeConfig(fileName, config!!)
                    }
                    Spacer(Modifier.width(12.dp))
                    DelayField(config!!.uBegin, editEnable) {
                        config!!.uBegin = it
                        macro!!.uDelay.begin = it
                        TextUtils.writeConfig(fileName, config!!)
                    }
                    Text(text = " ~ ", style = textStyle, color = PurgatoryColors.TextMuted)
                    DelayField(config!!.uEnd, editEnable) {
                        config!!.uEnd = it
                        macro!!.uDelay.end = it
                        TextUtils.writeConfig(fileName, config!!)
                    }
                }
            }
        }
    }
}

/** 深色面板卡片：统一底色、圆角与描边 */
@Composable
fun PanelCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth()
            .background(PurgatoryColors.Card, RoundedCornerShape(10.dp))
            .border(1.dp, PurgatoryColors.CardBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        content = content
    )
}

/** 设置行：左侧标签 + 右侧控件 */
@Composable
fun SettingRow(label: String, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = textStyle, color = PurgatoryColors.TextMuted)
        Spacer(Modifier.width(8.dp))
        content()
    }
}

/** 延迟数字输入框：仅2~4位数字时提交回调(持久化配置+同步宏引擎) */
@Composable
fun DelayField(value: Int, enabled: Boolean, onCommit: (Int) -> Unit) {
    var text by remember(value) { mutableStateOf(value.toString()) }
    EditText(
        value = text,
        onValueChange = { v ->
            text = v.filter { it.isDigit() }
            if (text.length in 2..4) onCommit(text.toInt())
        },
        singleLine = true,
        modifier = Modifier.width(40.dp).height(30.dp),
        enabled = enabled
    )
}


// Start application
@OptIn(ExperimentalComposeUiApi::class, ExperimentalMaterialApi::class)
/**
 * 应用入口：读取配置→创建宏引擎→注册全局钩子→
 * 装配主窗口(关闭最小化到托盘)、托盘图标与授权时间轮询。
 */
fun main() = application {

    //flatlaf是一个swing主题，可以通过在gradle中添加 implementation("com.formdev:flatlaf:2.3")使用
//     FlatIntelliJLaf.setup()
    config = TextUtils.readConfig(fileName)
    val pDelay = Delay(config!!.pStart, config!!.pStop, config!!.pBegin, config!!.pEnd)
    val uDelay = Delay(config!!.uStart, config!!.uStop, config!!.uBegin, config!!.uEnd)
    macro = Macro(config!!.version, config!!.xbutton, pDelay, uDelay)
    UIManager.put("TextComponent.arc", 5)
    UIManager.put("Component.focusWidth", 1)
    UIManager.put("Component.innerFocusWidth", 1)
    UIManager.put("Button.innerFocusWidth", 1)
    UIManager.put("TitlePane.unifiedBackground", true)
    UIManager.put("TitlePane.menuBarEmbedded", true)
    // 设置字体，设置字体抗锯齿
    System.setProperty("awt.useSystemAAFontSettings", "on")
    System.setProperty("swing.aatext", "true")

    // 将事件调度程序设置为swing-safe执行器服务。
    GlobalScreen.setEventDispatcher(SwingDispatchService())
    GlobalScreen.registerNativeHook() // 注册全局输入钩子(开始接收鼠标/键盘事件)

    //菜单里面有一个exit功能，这个变量判断是否关闭应用
    //是否退出
    var isOpen by remember { mutableStateOf(true) }
    //界面是否可见
    var isMainWindowVisible by remember { mutableStateOf(true) }
    // 显示托盘图标
    var isShowTray by remember { mutableStateOf(true) }
    // 窗口状态
    var windowState = WindowState(
        isMinimized = false,
        size = DpSize(330.dp, 400.dp),
        position = WindowPosition.Aligned(Alignment.Center)
    )
    //托盘状态
    val trayState = rememberTrayState()
    //通知
    val notification = rememberNotification("助手通知", "消息来自炼狱助手!")

    var autoState by remember { mutableStateOf(config!!.auto) }

    val icon = painterResource("macro.svg")


    //设置轮询内务15分一次获取服务器时间
    // 每15分钟轮询服务器时间，校验临时授权是否过期
    disposable = Observable.interval(1,15, TimeUnit.MINUTES)
        .subscribeOn(Schedulers.io())
        .observeOn(Schedulers.io())
        .subscribe {
            logger.info("时间轮询次数=" + it)
            getSysTime()
        }

    if (isOpen) {
        //onCloseRequest 一般写成这样 onCloseRequest = ::exitApplication
        //::exitApplications是系统调用，这里我们定义一个isOpen手动控制
        Window(
            onCloseRequest = {
                //点击退出按钮的反应
//                isOpen = false
                windowState.isMinimized = true
//                isShowTray = true
                isMainWindowVisible = false
            },
            icon = icon,
            title = title,
            visible = isMainWindowVisible,
            resizable = false,
            alwaysOnTop = false,
            state = windowState,
        ) {
            MenuBar {
                //mnemonic表示菜单快捷键，指定后按alt+对应的键是可以快速弹出菜单的
                Menu(text = "使用教程", mnemonic = 'F') {
                    Item(
                        text = "文档教程",
                        onClick = {
                            val url = "https://docs.qq.com/doc/DUG5mbElJd29Ud3hJ"
                            openUrl(url)
                        },
                        //显示快捷键
                        shortcut = KeyShortcut(Key.D, ctrl = true, alt = true),
                        icon = painterResource("pdf.svg")
                    )
                    Item(
                        text = "视频教程",
                        onClick = {
                            val url = "https://www.bilibili.com/video/BV1oQ4y177Xf/?share_source=copy_web&vd_source=aa575c65be8a88e034c089ec7e9f9e66"
                            openUrl(url)
                        },
                        shortcut = KeyShortcut(Key.V, ctrl = true, alt = true),
                        icon = painterResource("bilibili.svg")
                    )
                    Item(
                        text = "远程指导",
                        onClick = {
                            //QQ聊天窗口
                            val url = "https://wpa.qq.com/msgrd?v=3&uin=909429920&site=qq&menu=yes"
                            openUrl(url)
                        },
                        shortcut = KeyShortcut(Key.Q, ctrl = true, alt = true),
                        //可以自定义设置Icon，可以指定resource目录下的图片，也可以继承Painter自己话一个
                        icon = painterResource("qq.svg")
                    )
                }

                Menu(text = "关于软件", mnemonic = 'A') {
                    //CheckboxItem可以做判断隐藏显示一些功能
                    CheckboxItem(
                        text = "开机自启",
                        checked = autoState,
                        onCheckedChange = {
                            autoState = it
                            config!!.auto = it
                            TextUtils.writeConfig(fileName, config!!)
                            AutoRun(it)
                        },
                        icon = painterResource("auto.svg")
                    )
                    Separator()
                    Item(
                        text = "机器码",
                        onClick = {
                            val observable = Observable.create(ObservableOnSubscribe<Int> {
                                it.onNext(RxCode.MACHINE_DIALOG);
                                it.onComplete();
                            })
                            dialogObserver?.let { observable.subscribe(it) }
                        },
                        shortcut = KeyShortcut(Key.I, ctrl = true, alt = true),
                    )
                    Item(
                        text = "使用激活",
                        onClick = {
                            val observable = Observable.create(ObservableOnSubscribe<Int> {
                                it.onNext(RxCode.PERMANENT_ACTIVE);
                                it.onComplete();
                            })
                            dialogObserver?.let { observable.subscribe(it) }
                        },
                        shortcut = KeyShortcut(Key.R, ctrl = true, alt = true),
                    )
                    //菜单分割线
                    Separator()
                    //TrayIcon是一个自定义Painter，还是直接用图片比较好
                    Menu(text = "下载地址") {
                        Item(
                            text="提取码:Aut8",
                            icon = painterResource("cloud.svg")
                            , onClick = {
                                openUrl("https://www.123pan.com/s/y2B0Vv-AsUW3.html")
                            },
                            shortcut = KeyShortcut(Key.G, ctrl = true, alt = true)
                        )
                    }

                    Item(
                        text="退出",
                        icon = painterResource("exit.svg"),
                        onClick = { isOpen = false },
                        shortcut = KeyShortcut(Key.Escape),
                        mnemonic = 'E')
                }

                Menu(text = "温馨提示", mnemonic = 'A') {
                    Menu(text = "使用鼠标宏") {}
                    Separator()
                    Menu(text = "也可能十年"){}
                    Separator()
                    Menu(text = "请慎重使用") {}
                }
            }
            App()

        }

        //系统托盘
        if (isShowTray) {
            Tray(
                state = trayState,
                icon = icon,
                onAction = {
                    //双击打开界面
//                    isVisible = true
                    logger.info("onAction")
//                    isShowTray = false
                    windowState.isMinimized = false
                    isMainWindowVisible = true

                },
                menu = {
                    Item(
                        "显示" + title,
                        onClick = {
                            windowState.isMinimized = false
                            isMainWindowVisible = true
                        }
                    )
                    Item(
                        "发送系统通知",
                        onClick = {
                            trayState.sendNotification(notification)
                        }
                    )
                    Item(
                        "退出" + title,
                        onClick = {
                            isOpen = false
                        }
                    )
                }
            )
//            isMainWindowVisible = false
        }

    }
}

@Composable
fun globalDialog(clipboard : ClipboardManager) {
    val permanentState = remember { mutableStateOf(false) }
    val messageState = remember { mutableStateOf(false) }
    dialogObserver = object : Observer<Int> {
        override fun onSubscribe(d: Disposable) {
            logger.info("弹窗订阅到达")
        }
        override fun onNext(code: Int) {
            when(code) {
                RxCode.PERMANENT_ACTIVE -> {
                    permanentState.value = true
                    messageState.value = false
                }
                RxCode.MACHINE_DIALOG -> {
                    messageState.value = true
                    permanentState.value = false
                }
            }
            logger.info("弹窗订阅onNext")
        }

        override fun onError(e: Throwable) {
            logger.error("弹窗订阅onError")
        }

        override fun onComplete() {
            logger.info("弹窗订阅onComplete")
        }
    }
    MachineCodeDialog(messageState, onClose = { messageState.value = false}, clipboardManager = clipboard)
    ActiveCodeDialog(permanentState, onClose = { permanentState.value = false})

}


//打开浏览器
fun openUrl(url: String) {
    val desktop = Desktop.getDesktop()
    try {
        desktop.browse(URI(url))
    } catch (e: IOException) {
        e.printStackTrace()
    }
}


/**
 * 获取系统时间
 */
fun getSysTime() {
    val retrofit = Retrofit.Builder()
        .baseUrl("https://api.m.taobao.com")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
    val service = retrofit.create(TimeService::class.java)
    val sysTimeCall = service.getSysTime("mtop.common.getTimestamp")
    val sysTime = arrayOf<SysTime?>(null)

    //execute()方法会阻塞直到服务器返回数据
    //enqueue()方法会立即返回，不会阻塞
    val observable = Observable.create(ObservableOnSubscribe<Int> {

        sysTimeCall!!.enqueue(object : Callback<SysTime?> {
            override fun onResponse(call: Call<SysTime?>, response: Response<SysTime?>) {
                sysTime[0] = response.body()
                val currentTime = sysTime[0]?.getData()?.getT()?.toLong() ?: 0L
                if (currentTime > activeDate) {
                    it.onNext(RxCode.LICENSE_INVALID);
                } else {
                    logger.info("没过期一切正常使用")
                }
                it.onComplete()

            }

            override fun onFailure(call: Call<SysTime?>, throwable: Throwable) {
                it.onError(throwable)
            }
        })

    })
    observer?.let { observable.subscribe(it) }

}
