package dev.aaa1115910.bv.util

import android.content.Context
import android.widget.Toast

object ToastHook {
    @Volatile
    var onToast: ((String) -> Unit)? = null
}

fun String.toast(context: Context, duration: Int = Toast.LENGTH_SHORT) {
    Toast.makeText(context, this, duration).show()
    ToastHook.onToast?.invoke(this)
}

fun Int.toast(context: Context, duration: Int = Toast.LENGTH_SHORT) {
    val text = context.getText(this).toString()
    Toast.makeText(context, text, duration).show()
    ToastHook.onToast?.invoke(text)
}