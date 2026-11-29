/*****************************************************************************
 *   file: SoundManager.java
 *   author: Keanu Arao
 *   class: CS 4450 - Computer Graphics
 *
 *   assignment: Final Program
 *   date last modified: 11/28/2026
 *
 *   purpose: Manages in-game audio playback using Java's Sound API (Clip).
 *            Handles loading WAV audio resources, looping background music,
 *            playing movement footstep sound effects, toggling mute state,
 *            and releasing audio system resources on exit.
 **************************************************************************** */
package Main.audio;

import java.io.BufferedInputStream;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import org.newdawn.slick.util.ResourceLoader;

public class SoundManager {
    
    private final String MUSIC_PATH = "lib/sounds/mc_music_sweden_c418.wav";
    private final String STEP_PATH = "lib/sounds/mc_footsteps_grass.wav";
    
    private Clip musicClip;
    private Clip stepClip;
    private boolean muted;

    // Public Method: SoundManager
    // Purpose: constructor that initializes audio clips and mute state (Requirements 6 & 8)
    public SoundManager() {
        musicClip = null;
        stepClip = null;
        muted = false;
    }

    // Public Method: init
    // Purpose: loads the background music and footstep WAV files into Clip objects
    public void init() {
        musicClip = loadClip(MUSIC_PATH);
        stepClip = loadClip(STEP_PATH);
    }

    // Private Method: loadClip
    // Purpose: opens an audio input stream from the given resource path and
    //          returns an initialized Clip ready for playback
    private Clip loadClip(String path) {
        try {
            AudioInputStream audioIn = AudioSystem.getAudioInputStream(
                    new BufferedInputStream(ResourceLoader.getResourceAsStream(path))
            );
            Clip clip = AudioSystem.getClip();
            clip.open(audioIn);
            return clip;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // Public Method: playMusic
    // Purpose: starts continuous looping playback of the background music clip
    public void playMusic() {
        if (musicClip != null && !muted) {
            musicClip.loop(Clip.LOOP_CONTINUOUSLY);
        }
    }

    // Public Method: playStep
    // Purpose: rewinds and plays the footstep sound effect when unmuted and not already playing
    public void playStep(boolean stop) {
        if (stepClip != null && !muted && !stepClip.isRunning()) {
            stepClip.setFramePosition(0);
            stepClip.loop(Clip.LOOP_CONTINUOUSLY);
        }
        if (stop) {
            stepClip.stop();
        }
    }

    // Public Method: toggleMute
    // Purpose: toggles the audio mute flag and stops or resumes background music playback
    public void toggleMute() {
        muted = !muted;
        if (musicClip != null) {
            if (muted) {
                musicClip.stop();
            } else {
                musicClip.loop(Clip.LOOP_CONTINUOUSLY);
            }
        }
        if (muted && stepClip != null && stepClip.isRunning()) {
            stepClip.stop();
        }
    }

    // Public Method: isMuted
    // Purpose: returns the current mute state of the sound manager
    public boolean isMuted() {
        return muted;
    }

    // Public Method: cleanup
    // Purpose: stops and closes all loaded audio clips to release system resources
    public void cleanup() {
        if (musicClip != null) {
            musicClip.stop();
            musicClip.close();
        }
        if (stepClip != null) {
            stepClip.stop();
            stepClip.close();
        }
    }
}