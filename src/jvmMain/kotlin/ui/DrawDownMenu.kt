package ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

/****
 *** author：lao
 *** package：ui
 *** project：CFPurgatory
 *** name：DrawDownMenu
 *** date：2024/1/2  22:19
 *** filename：DrawDownMenu
 *** desc：深色主题下拉选择框
 ***/

@Composable
/** 深色下拉选择框：选中索引持久化到config并同步到宏引擎 */
fun dropDownMenu(initialIndex: Int = config!!.xbutton, items: List<String>, onSelected: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    var selectedIndex by remember { mutableStateOf(initialIndex) }

    Box(
        modifier = Modifier
            .background(PurgatoryColors.Field, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
    ) {
        //显示选中项 + 箭头
        Row(
            modifier = Modifier
                .clickable { expanded = true }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = items[selectedIndex],
                style = textStyle,
                color = PurgatoryColors.TextPrimary
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                painter = painterResource("arrow.svg"),
                contentDescription = null,
                tint = PurgatoryColors.TextMuted,
                modifier = Modifier.size(12.dp)
            )
        }
        //下拉选项
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(PurgatoryColors.Card, RoundedCornerShape(8.dp))
                .width(220.dp)
        ) {
            items.forEachIndexed { index, s ->
                DropdownMenuItem(onClick = {
                    selectedIndex = index
                    onSelected(index)
                    expanded = false
                }) {
                    Text(
                        s,
                        style = textStyle,
                        color = if (index == selectedIndex)
                            PurgatoryColors.PrimarySoft
                        else PurgatoryColors.TextMuted
                    )
                }
            }
        }
    }
}
