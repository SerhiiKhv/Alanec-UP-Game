package com.example.sololeveling

import androidx.compose.animation.core.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

// Only the incoming screen is composed. Outgoing screens must release their
// BackHandlers, timers and battle views as soon as navigation changes.
internal fun Modifier.sceneChange(destination:Any)=composed {
    val reveal=remember { Animatable(1f) }
    var previous by remember { mutableStateOf(destination) }
    LaunchedEffect(destination){
        if(previous!=destination){
            previous=destination
            reveal.snapTo(0f)
            reveal.animateTo(1f,tween(185,easing=LinearOutSlowInEasing))
        }
    }
    graphicsLayer {
        val t=if(previous==destination)reveal.value else 0f
        alpha=.38f+.62f*t
        translationX=10.dp.toPx()*(1f-t)
    }
}

internal fun Modifier.windowArrival()=composed {
    val reveal=remember { Animatable(0f) }
    LaunchedEffect(Unit){reveal.animateTo(1f,tween(205,easing=LinearOutSlowInEasing))}
    graphicsLayer {
        alpha=.25f+.75f*reveal.value
        scaleX=.954f+.046f*reveal.value
        scaleY=scaleX
        translationY=9.dp.toPx()*(1f-reveal.value)
    }
}

@Composable
internal fun Modifier.pressResponse(source:MutableInteractionSource):Modifier {
    val down by source.collectIsPressedAsState()
    val amount=animateFloatAsState(if(down)1f else 0f,tween(if(down)60 else 125),label="Натискання")
    return graphicsLayer {
        scaleX=1f-.045f*amount.value
        scaleY=scaleX
        translationY=1.dp.toPx()*amount.value
    }
}

@Composable
internal fun Modifier.jewelTap(label:String?=null,action:()->Unit):Modifier {
    val source=remember { MutableInteractionSource() }
    return pressResponse(source).clickable(
        interactionSource=source,indication=androidx.compose.foundation.LocalIndication.current,
        role=Role.Button,onClickLabel=label,onClick=action)
}
