package com.example.sololeveling

import android.view.ViewTreeObserver
import android.view.Window
import androidx.compose.foundation.layout.*
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

internal fun Window.hideGameBars(){
    val controller=WindowCompat.getInsetsController(this,decorView)
    controller.systemBarsBehavior=WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    controller.hide(WindowInsetsCompat.Type.systemBars())
}

// A Compose dialog owns a window separate from the Activity. Reapply on focus
// after a nested dialog closes, without suppressing the keyboard or swipe gestures.
@Composable
private fun KeepImmersive(){
    val view=LocalView.current
    DisposableEffect(view){
        val window=(view.parent as? DialogWindowProvider)?.window
        val listener=ViewTreeObserver.OnWindowFocusChangeListener{focused->
            if(focused)window?.hideGameBars()
        }
        window?.hideGameBars()
        view.viewTreeObserver.addOnWindowFocusChangeListener(listener)
        onDispose{
            val observer=view.viewTreeObserver
            if(observer.isAlive)observer.removeOnWindowFocusChangeListener(listener)
        }
    }
}

@Composable
internal fun GameDialog(onDismissRequest:()->Unit,content:@Composable ()->Unit){
    Dialog(onDismissRequest=onDismissRequest,
        properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)){
        KeepImmersive()
        Box(Modifier.windowInsetsPadding(WindowInsets.displayCutout).imePadding().windowArrival()){
            content()
        }
    }
}

@Composable
internal fun GameAlertDialog(
    onDismissRequest:()->Unit,
    confirmButton:@Composable ()->Unit,
    dismissButton:(@Composable ()->Unit)?=null,
    title:(@Composable ()->Unit)?=null,
    text:@Composable ()->Unit,
    containerColor:Color=Bg2
){
    AlertDialog(
        onDismissRequest=onDismissRequest,
        title=title,text=text,containerColor=containerColor,
        shape=RoundedCornerShape(18.dp),titleContentColor=Gold,textContentColor=Ivory,tonalElevation=0.dp,
        confirmButton={KeepImmersive();confirmButton()},
        dismissButton=dismissButton,
        modifier=Modifier.windowInsetsPadding(WindowInsets.displayCutout).imePadding().windowArrival()
            .border(gameEdge(true),RoundedCornerShape(18.dp)).giltCorners(),
        properties=DialogProperties(decorFitsSystemWindows=false)
    )
}
