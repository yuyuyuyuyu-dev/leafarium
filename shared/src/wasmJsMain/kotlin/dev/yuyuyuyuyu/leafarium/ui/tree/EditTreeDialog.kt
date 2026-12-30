package dev.yuyuyuyuyu.leafarium.ui.tree

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.yuyuyuyuyu.leafarium.data.MyAccount
import dev.yuyuyuyuyu.leafarium.data.Tree
import dev.yuyuyuyuyu.leafarium.data.TreeEdit
import dev.yuyuyuyuyu.leafarium.theme.LeafariumColors
import dev.yuyuyuyuyu.leafarium.ui.form.FieldError
import dev.yuyuyuyuyu.leafarium.ui.form.FormField
import dev.yuyuyuyuyu.leafarium.ui.form.FormInput
import dev.yuyuyuyuyu.leafarium.ui.form.FormInputKind
import kotlinx.coroutines.launch

@Composable
fun EditTreeDialog(
    tree: Tree,
    myAccount: MyAccount,
    onSaved: (Tree) -> Unit,
    onDismiss: () -> Unit,
) {
    val name = rememberTextFieldState(initialText = tree.name)
    val handle = rememberTextFieldState(initialText = tree.handle)
    var saving by remember { mutableStateOf(false) }
    var nameFailure by remember { mutableStateOf<String?>(null) }
    var handleFailure by remember { mutableStateOf<String?>(null) }
    var saveFailure by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val save: () -> Unit = save@{
        if (saving) return@save
        val chosen = chosenTreeFrom(typedName = name.text, typedHandle = handle.text)
        nameFailure = chosen.nameFailure
        handleFailure = chosen.handleFailure
        saveFailure = null
        if (nameFailure != null || handleFailure != null) return@save
        saving = true
        scope.launch {
            when (val edit = myAccount.editTree(tree = tree, name = chosen.name, handle = chosen.handle)) {
                is TreeEdit.Saved -> {
                    onSaved(edit.tree)
                    onDismiss()
                }

                TreeEdit.HandleTaken -> {
                    handleFailure = "That handle is taken. Try another one."
                }

                TreeEdit.Failed -> {
                    saveFailure = "Your changes could not be saved. Try again."
                }
            }
            saving = false
        }
    }
    val close = { if (!saving) onDismiss() }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = LeafariumColors.Surface,
            modifier =
                Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .padding(16.dp),
        ) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                EditTreeHeader(saving = saving, onClose = close, onSave = save)
                HorizontalDivider(color = LeafariumColors.Line)
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    FormField(label = "Name", supportingText = { nameFailure?.let { FieldError(text = it) } }) {
                        FormInput(kind = FormInputKind.Name, state = name, isError = nameFailure != null)
                    }
                    FormField(label = "Handle", supportingText = { handleFailure?.let { FieldError(text = it) } }) {
                        FormInput(kind = FormInputKind.Handle, state = handle, onSubmit = save, isError = handleFailure != null)
                    }
                    saveFailure?.let { FieldError(text = it) }
                }
            }
        }
    }
}

@Composable
private fun EditTreeHeader(
    saving: Boolean,
    onClose: () -> Unit,
    onSave: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconButton(onClick = onClose, enabled = !saving) {
            Icon(Icons.Rounded.Close, contentDescription = "Close")
        }
        Text("Edit Tree", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).semantics { heading() })
        Button(onClick = onSave, enabled = !saving, modifier = Modifier.heightIn(min = 44.dp)) {
            Text("Save")
        }
    }
}
