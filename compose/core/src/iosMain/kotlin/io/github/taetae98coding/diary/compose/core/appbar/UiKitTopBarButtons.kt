package io.github.taetae98coding.diary.compose.core.appbar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import io.github.taetae98coding.diary.compose.core.graphics.rememberTemplateUIImage
import io.github.taetae98coding.diary.compose.icon.ArrowBack
import io.github.taetae98coding.diary.compose.icon.DiaryIcons
import io.github.taetae98coding.diary.compose.icon.MoreVert

@Composable
internal fun rememberUiKitTopBarNavigateUpButton(navigateUp: DiaryTopBarNavigateUp): UiKitTopBarButton =
    UiKitTopBarButton(
        id = "navigateUp",
        image = rememberTemplateUIImage(imageVector = DiaryIcons.ArrowBack, size = DiaryTopBarDefaults.IosIconSize),
        text = null,
        contentDescription = navigateUp.contentDescription.orEmpty(),
        stateDescription = null,
        isEnabled = true,
        isInProgress = false,
        isHighlighted = false,
        isToggle = false,
        isVisible = true,
        menuItems = emptyList(),
        onClick = navigateUp.onClick,
    )

@Composable
internal fun rememberUiKitTopBarButton(action: DiaryTopBarAction): UiKitTopBarButton =
    when (action) {
        is DiaryTopBarAction.Icon ->
            UiKitTopBarButton(
                id = action.key,
                image = rememberTemplateUIImage(imageVector = action.icon, size = DiaryTopBarDefaults.IosIconSize),
                text = null,
                contentDescription = action.contentDescription,
                stateDescription = null,
                isEnabled = action.isEnabled,
                isInProgress = action.isInProgress,
                isHighlighted = false,
                isToggle = false,
                isVisible = action.isVisible,
                menuItems = emptyList(),
                onClick = action.onClick,
            )

        is DiaryTopBarAction.Toggle ->
            UiKitTopBarButton(
                id = action.key,
                image = rememberTemplateUIImage(imageVector = action.icon, size = DiaryTopBarDefaults.IosIconSize),
                text = null,
                contentDescription = action.contentDescription,
                stateDescription = null,
                isEnabled = true,
                isInProgress = action.isInProgress,
                isHighlighted = action.isChecked,
                isToggle = true,
                isVisible = true,
                menuItems = emptyList(),
                onClick = action.onClick,
            )

        is DiaryTopBarAction.Applied ->
            UiKitTopBarButton(
                id = action.key,
                image = rememberTemplateUIImage(imageVector = action.icon, size = DiaryTopBarDefaults.IosIconSize),
                text = null,
                contentDescription = action.contentDescription,
                stateDescription = action.appliedStateDescription.takeIf { action.isApplied },
                isEnabled = true,
                isInProgress = false,
                isHighlighted = action.isApplied,
                isToggle = false,
                isVisible = true,
                menuItems = emptyList(),
                onClick = action.onClick,
            )

        is DiaryTopBarAction.Text -> uiKitTopBarTextButton(action = action)

        is DiaryTopBarAction.More -> rememberUiKitTopBarMoreButton(action = action)
    }

private fun uiKitTopBarTextButton(action: DiaryTopBarAction.Text): UiKitTopBarButton =
    UiKitTopBarButton(
        id = TEXT_BUTTON_ID,
        image = null,
        text = action.text,
        contentDescription = action.contentDescription,
        stateDescription = null,
        isEnabled = true,
        isInProgress = false,
        isHighlighted = false,
        isToggle = false,
        isVisible = true,
        menuItems = emptyList(),
        onClick = action.onClick,
    )

@Composable
private fun rememberUiKitTopBarMoreButton(action: DiaryTopBarAction.More): UiKitTopBarButton =
    UiKitTopBarButton(
        id = MORE_BUTTON_ID,
        image = rememberTemplateUIImage(imageVector = DiaryIcons.MoreVert, size = DiaryTopBarDefaults.IosIconSize),
        text = null,
        contentDescription = action.contentDescription,
        stateDescription = null,
        isEnabled = true,
        isInProgress = action.isInProgress,
        isHighlighted = false,
        isToggle = false,
        isVisible = true,
        menuItems = action.items.map { item -> key(item.key) { rememberUiKitTopBarMenuItem(item = item) } },
        onClick = {},
    )

@Composable
private fun rememberUiKitTopBarMenuItem(item: DiaryTopBarMenuItem): UiKitTopBarMenuItem =
    UiKitTopBarMenuItem(
        id = item.key,
        text = item.text,
        image = rememberTemplateUIImage(imageVector = item.icon, size = DiaryTopBarDefaults.IosIconSize),
        isEnabled = item.isEnabled && !item.isInProgress,
        isDestructive = item.isDestructive,
        onClick = item.onClick,
    )

private const val TEXT_BUTTON_ID = "text"
private const val MORE_BUTTON_ID = "more"
