/*****************************************************************************
 *   file: SoundManager.java
 *   author: Keanu Arao
 *   class: CS 4450 - Computer Graphics
 *
 *   assignment: Final Program
 *   date last modified: 12/1/2026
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
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.FloatControl;
import java.util.Random;


public class SoundManager {
    
    private final String[] MUSIC_TRACKS = {
            "lib/sounds/mc_music_moog_city_c418.wav",
            "lib/sounds/mc_music_subwoofer_lullaby_c418.wav",
            "lib/sounds/mc_music_sweden_c418.wav"};
    private final String STEP_PATH = "lib/sounds/mc_footsteps_grass.wav";
    private final float DEFAULT_VOLUME = 0.15f;
    private final float VOLUME_STEP = 0.05f;
    private final int STEP_BUFFER_SIZE = 2048;
    private final int MUSIC_BUFFER_SIZE = 16384;
    
    private Clip musicClip;
    private Clip stepClip;
    private boolean muted;
    private float volume;
    
    // Public Method: SoundManager
    // Purpose: constructor that initializes audio clips and mute state (Requirements 6 & 8)
    public SoundManager() {
        musicClip = null;
        stepClip = null;
        muted = false;
        volume = DEFAULT_VOLUME;
    }

    // Public Method: init
    // Purpose: loads the background music and footstep WAV files into Clip objects
    public void init() {
        Random rand = new Random();
        String chosenTrack = MUSIC_TRACKS[rand.nextInt(MUSIC_TRACKS.length)];
        
        musicClip = loadClip(chosenTrack, MUSIC_BUFFER_SIZE);
        stepClip = loadClip(STEP_PATH, STEP_BUFFER_SIZE);
        
        applyVolume();
        if (stepClip != null) {
            stepClip.setFramePosition(stepClip.getFrameLength() - 1);
            stepClip.start();
        }
    }

    // Private Method: loadClip
    // Purpose: opens an audio input stream from the given resource path and
    //          returns an initialized Clip ready for playback
    private Clip loadClip(String path, int bufferSize) {
        try {
            AudioInputStream audioIn = AudioSystem.getAudioInputStream(
                    new BufferedInputStream(ResourceLoader.getResourceAsStream(path))
            );
            AudioFormat format = audioIn.getFormat();
            DataLine.Info info = new DataLine.Info(Clip.class, format, bufferSize);
            Clip clip = AudioSystem.getClip();
            clip.open(audioIn);
            return clip;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // Public Method: applyVolume
    // Purpose: converts the linear volume into dB and updates MASTER_GAIN
    //          on both the music and footsteps
    private void applyVolume() {
        setClipGain(musicClip, muted ? 0.0f : volume);
        setClipGain(stepClip, muted ? 0.0f : volume);
    }
    
    // public Method: setClipGain
    // Purpose: sets the MASTER_GAIN FloatControl in decibels on given Clip
    private void setClipGain(Clip clip, float linearVolume) {
        if (clip == null || !clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            return;
        }
        FloatControl gainControl = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        if (linearVolume <= 0.001f) {
            gainControl.setValue(gainControl.getMinimum());
        } else {
            float dB = (float) (20.0 * Math.log10(linearVolume));
            dB = Math.max(gainControl.getMinimum(), Math.min(dB, gainControl.getMaximum()));
            gainControl.setValue(dB);
        }
    }
    
    // Public Method: increaseVolume
    // Purpose: raises audio volume by one step up to a max of 1.0 (100%)
    public void increaseVolume() {
        volume = Math.min(1.0f, volume + VOLUME_STEP);
        muted = false;
        applyVolume();
        if (musicClip != null && !musicClip.isRunning()) {
            musicClip.loop(Clip.LOOP_CONTINUOUSLY);
        }
    }
    
    // Public Method: decreaseVolume
    // Purpose: lowers audio volume by one step down to a minimum of 0.0 (0%)
    public void decreaseVolume() {
        volume = Math.max(0.0f, volume - VOLUME_STEP);
        applyVolume();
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

    // Public Method: getVolume
    // Purpose: returns current linear volume
    public float getVolume() {
        return volume;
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