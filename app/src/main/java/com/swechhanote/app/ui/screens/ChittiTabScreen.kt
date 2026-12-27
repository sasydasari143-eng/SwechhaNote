package com.swechhanote.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.chittilekkalu.app.model.ChittiItem
import com.chittilekkalu.app.model.EmiItem
import com.chittilekkalu.app.ui.AddEditChittiScreen
import com.chittilekkalu.app.ui.AddEditEmiScreen
import com.chittilekkalu.app.ui.ChittiDetailScreen
import com.chittilekkalu.app.ui.ChittiLekkaluTheme
import com.chittilekkalu.app.ui.EmiDetailScreen
import com.chittilekkalu.app.ui.HomeScreen as ChittiHomeScreen

private sealed class ChittiSubScreen {
    data object Home : ChittiSubScreen()
    data class AddEditChitti(val editing: ChittiItem?) : ChittiSubScreen()
    data class ChittiDetail(val chittiId: String) : ChittiSubScreen()
    data class AddEditEmi(val editing: EmiItem?) : ChittiSubScreen()
    data class EmiDetail(val emiId: String) : ChittiSubScreen()
}

@Composable
fun ChittiTabScreen(
    chittis: List<ChittiItem>,
    emis: List<EmiItem>,
    onUpsertChitti: (ChittiItem) -> Unit,
    onDeleteChitti: (String) -> Unit,
    onUpsertEmi: (EmiItem) -> Unit,
    onDeleteEmi: (String) -> Unit
) {
    var innerTab by remember { mutableIntStateOf(0) }
    var subScreen by remember { mutableStateOf<ChittiSubScreen>(ChittiSubScreen.Home) }

    BackHandler(enabled = subScreen != ChittiSubScreen.Home) {
        subScreen = ChittiSubScreen.Home
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ChittiLekkaluTheme {
            when (val current = subScreen) {
                is ChittiSubScreen.Home -> {
                    ChittiHomeScreen(
                        chittis = chittis,
                        emis = emis,
                        selectedHomeTab = innerTab,
                        onSelectHomeTab = { innerTab = it },
                        onAddChitti = { subScreen = ChittiSubScreen.AddEditChitti(null) },
                        onSelectChitti = { item -> subScreen = ChittiSubScreen.ChittiDetail(item.id) },
                        onEditChitti = { item -> subScreen = ChittiSubScreen.AddEditChitti(item) },
                        onDeleteChitti = { item -> onDeleteChitti(item.id) },
                        onAddEmi = { subScreen = ChittiSubScreen.AddEditEmi(null) },
                        onSelectEmi = { emi -> subScreen = ChittiSubScreen.EmiDetail(emi.id) },
                        onEditEmi = { emi -> subScreen = ChittiSubScreen.AddEditEmi(emi) },
                        onDeleteEmi = { emi -> onDeleteEmi(emi.id) }
                    )
                }

                is ChittiSubScreen.AddEditChitti -> {
                    AddEditChittiScreen(
                        existingItem = current.editing,
                        onCancel = {
                            subScreen = if (current.editing != null) {
                                ChittiSubScreen.ChittiDetail(current.editing.id)
                            } else ChittiSubScreen.Home
                        },
                        onSave = { saved ->
                            onUpsertChitti(saved)
                            innerTab = 0
                            subScreen = ChittiSubScreen.ChittiDetail(saved.id)
                        }
                    )
                }

                is ChittiSubScreen.ChittiDetail -> {
                    val active = chittis.firstOrNull { it.id == current.chittiId }
                    if (active == null) {
                        subScreen = ChittiSubScreen.Home
                    } else {
                        ChittiDetailScreen(
                            item = active,
                            allChittis = chittis,
                            onBackHome = { innerTab = 0; subScreen = ChittiSubScreen.Home },
                            onEdit = { subScreen = ChittiSubScreen.AddEditChitti(active) },
                            onAddNew = { subScreen = ChittiSubScreen.AddEditChitti(null) },
                            onSwitchChitti = { other -> subScreen = ChittiSubScreen.ChittiDetail(other.id) }
                        )
                    }
                }

                is ChittiSubScreen.AddEditEmi -> {
                    AddEditEmiScreen(
                        existingItem = current.editing,
                        onCancel = {
                            subScreen = if (current.editing != null) {
                                ChittiSubScreen.EmiDetail(current.editing.id)
                            } else ChittiSubScreen.Home
                        },
                        onSave = { saved ->
                            onUpsertEmi(saved)
                            innerTab = 1
                            subScreen = ChittiSubScreen.EmiDetail(saved.id)
                        }
                    )
                }

                is ChittiSubScreen.EmiDetail -> {
                    val activeEmi = emis.firstOrNull { it.id == current.emiId }
                    if (activeEmi == null) {
                        subScreen = ChittiSubScreen.Home
                    } else {
                        EmiDetailScreen(
                            item = activeEmi,
                            onBack = { innerTab = 1; subScreen = ChittiSubScreen.Home },
                            onEdit = { subScreen = ChittiSubScreen.AddEditEmi(activeEmi) }
                        )
                    }
                }
            }
        }
    }
}