package com.theslugger.yamabiko.ui

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.theslugger.yamabiko.YamabikoApp
import java.io.File

private const val FILE_NAME = "yamabiko-backup.json"

@Composable
fun BackupSection() {
    val context = LocalContext.current
    val store = (context.applicationContext as YamabikoApp).store
    var nodes by rememberSaveable { mutableStateOf(true) }
    var settings by rememberSaveable { mutableStateOf(true) }
    // Used only on devices without a system file picker (common on TV boxes).
    val localFile = File(context.getExternalFilesDir(null), FILE_NAME)

    fun export(uri: Uri?) {
        toast(context) {
            val text = store.exportBackup(nodes, settings)
            if (uri == null) localFile.writeText(text)
            else context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(text.toByteArray()) }
            if (uri == null) "已备份到 ${localFile.absolutePath}" else "备份完成"
        }
    }

    fun restore(uri: Uri?) {
        toast(context) {
            val text = if (uri == null) localFile.readText()
            else context.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
            "已恢复 " + store.importBackup(text, nodes, settings) + "，请重新连接"
        }
    }

    val creator = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { if (it != null) export(it) }
    val opener = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { if (it != null) restore(it) }

    Column(verticalArrangement = Arrangement.Center) {
        Text("备份与恢复（文件含节点密码，请妥善保管）")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = nodes, onCheckedChange = { nodes = it })
            Text("节点")
            Checkbox(checked = settings, onCheckedChange = { settings = it })
            Text("设置（含分流与自定义规则）")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(androidx.compose.ui.unit.Dp(12f))) {
            OutlinedButton(enabled = nodes || settings, onClick = {
                try { creator.launch(FILE_NAME) } catch (_: Exception) { export(null) }
            }) { Text("备份到文件") }
            OutlinedButton(enabled = nodes || settings, onClick = {
                try { opener.launch(arrayOf("*/*")) } catch (_: Exception) { restore(null) }
            }) { Text("从文件恢复") }
        }
    }
}

private fun toast(context: Context, block: () -> String) {
    val message = try { block() } catch (e: Exception) { "失败: ${e.message}" }
    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
}
