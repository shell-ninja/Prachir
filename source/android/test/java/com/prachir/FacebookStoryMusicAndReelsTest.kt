package com.prachir

import com.prachir.FacebookReelsDetector.StoryComposerSnapshot
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FacebookStoryMusicAndReelsTest {

    @Test
    fun storyComposerAndMusicPicker_allowedEvenWhenPreviewingAudioOrUnselectedReelTabPresent() {
        val storyMusicPicker = StoryComposerSnapshot(
            classNamesLower = listOf("com.facebook.inspiration.music.picker.MusicPickerActivity"),
            textsAndDescsLower = listOf("choose music", "search music", "for you", "saved", "pause", "done"),
            viewIdsLower = listOf("com.facebook.katana:id/music_picker_play_button"),
            hasSeekBarOrTrimmer = true
        )
        assertTrue(FacebookReelsDetector.isStoryComposerOrMusicPickerPure(storyMusicPicker))

        val storyEditorWithAudioTrimmer = StoryComposerSnapshot(
            classNamesLower = listOf("com.facebook.inspiration.activity.InspirationCameraActivity"),
            textsAndDescsLower = listOf("create story", "stickers", "text", "draw", "music", "reel", "pause", "lyrics", "done"),
            hasSeekBarOrTrimmer = true
        )
        assertTrue(FacebookReelsDetector.isStoryComposerOrMusicPickerPure(storyEditorWithAudioTrimmer))

        val storyEditorToolbarOnly = StoryComposerSnapshot(
            textsAndDescsLower = listOf("your story", "stickers", "text", "music", "effects", "share to story"),
            hasSeekBarOrTrimmer = false
        )
        assertTrue(FacebookReelsDetector.isStoryComposerOrMusicPickerPure(storyEditorToolbarOnly))
    }

    @Test
    fun publicReelsShareSheetAndWatchViewer_neverBypassStoryExemption() {
        val reelWithShareToStorySheet = StoryComposerSnapshot(
            classNamesLower = listOf("com.facebook.fbshorts.viewer.FbReelsViewerActivity"),
            textsAndDescsLower = listOf("share to story", "original audio", "remix this reel", "pause", "like", "comment"),
            viewIdsLower = listOf("com.facebook.katana:id/fb_shorts_viewer_container", "com.facebook.katana:id/reels_audio_pill")
        )
        assertFalse(FacebookReelsDetector.isStoryComposerOrMusicPickerPure(reelWithShareToStorySheet))

        val inspirationReelViewer = StoryComposerSnapshot(
            classNamesLower = listOf("com.facebook.inspiration.viewer.InspirationReelViewerActivity"),
            textsAndDescsLower = listOf("add a comment", "original audio", "share to story"),
            viewIdsLower = listOf("com.facebook.katana:id/reels_viewer_root")
        )
        assertFalse(FacebookReelsDetector.isStoryComposerOrMusicPickerPure(inspirationReelViewer))

        val genericFeedScreen = StoryComposerSnapshot(
            classNamesLower = listOf("com.facebook.katana.activity.FbMainTabActivity"),
            textsAndDescsLower = listOf("home", "friends", "watch", "notifications", "menu")
        )
        assertFalse(FacebookReelsDetector.isStoryComposerOrMusicPickerPure(genericFeedScreen))
    }
}
