package com.example.bookreader.ui.reader

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Связь между оболочкой читалки (меню, жесты, ползунок) и «телом», которое показывает текст
 * (страницы или лента). Тело публикует позицию и регистрирует команды; оболочка их вызывает.
 */
class BodyState(startBlock: Int, startChar: Int) {
    var block by mutableIntStateOf(startBlock)
    var char by mutableIntStateOf(startChar)
    var fraction by mutableFloatStateOf(0f)
    var pageText by mutableStateOf("")

    var turn: (Int) -> Unit = NO_OP
    var jumpBlock: (Int) -> Unit = NO_OP
    var jumpFraction: (Float) -> Unit = NO_OP

    /** Вызывается телом при уходе с экрана, чтобы команды не держали ссылки на уничтоженный UI. */
    fun clearCommands() {
        turn = NO_OP
        jumpBlock = NO_OP
        jumpFraction = NO_OP
    }

    private companion object {
        val NO_OP: (Any?) -> Unit = {} // (Any?) -> Unit подходит как (Int) -> Unit и (Float) -> Unit
    }
}
