package ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import utils.MachineCodeUtil

/****
 *** author：lao
 *** package：
 *** project：CFPurgatory
 *** name：MachineCodeDialog
 *** date：2024/1/2  16:00
 *** filename：MachineCodeDialog
 *** desc：机器码弹窗(深色主题)
 ***/

@OptIn(ExperimentalMaterialApi::class)
@Composable
/** 机器码弹窗：展示本机MD5机器码并提供复制，供作者生成激活码 */
fun MachineCodeDialog(alertDialog: MutableState<Boolean>, onClose: () -> Unit, clipboardManager: ClipboardManager) {
    var code = MachineCodeUtil.getThisMachineCodeMd5()
    if (alertDialog.value) {
        AlertDialog(
            onDismissRequest = { alertDialog.value = false },
            title = { Text(text = "机器码", style = textStyle, color = PurgatoryColors.TextPrimary) },
            text = {
                val length = code.length
                val str = code.substring(0, length / 2) + "\n" + code.substring(length / 2 , length)
                Text(text = str, style = textStyle, color = PurgatoryColors.TextMuted)
            }, confirmButton = {
                Button(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(code))
                        alertDialog.value = false
                        onClose()
                    },
                    colors = ButtonDefaults.buttonColors(
                        backgroundColor = PurgatoryColors.Primary,
                        contentColor = PurgatoryColors.TextPrimary
                    )
                ) {
                    Text(text = "复制", style = textStyle)
                }

            }, dismissButton = {
                Button(
                    onClick = {
                        alertDialog.value = false
                        onClose()
                    },
                    colors = ButtonDefaults.buttonColors(
                        backgroundColor = PurgatoryColors.Field,
                        contentColor = PurgatoryColors.TextMuted
                    )
                ) {
                    Text(text = "取消", style = textStyle)
                }
            })
    }
}


