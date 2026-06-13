package com.devin.ytradio.client;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.SourceDataLine;

import com.devin.ytradio.YtRadioMod;

/**
 * Streams raw PCM audio from the relay server and plays it through a SourceDataLine.
 * The relay server takes care of pulling the audio from YouTube and transcoding it
 * to signed 16-bit little-endian stereo PCM at 44.1 kHz.
 */
public class RadioPlayer extends Thread {

    private static final float SAMPLE_RATE = 44100f;
    private static final AudioFormat FORMAT = new AudioFormat(SAMPLE_RATE, 16, 2, true, false);

    private final String serverUrl;
    private final String youtubeUrl;
    private final int connectTimeout;

    private volatile boolean running = true;
    private volatile boolean paused = false;
    private volatile boolean repeat;
    private volatile float volume;
    private volatile String status = "Connecting...";

    private SourceDataLine line;
    private HttpURLConnection connection;

    public RadioPlayer(String serverUrl, String youtubeUrl, float volume, boolean repeat, int connectTimeout) {
        super("YtRadio-Player");
        setDaemon(true);
        this.serverUrl = serverUrl;
        this.youtubeUrl = youtubeUrl;
        this.volume = volume;
        this.repeat = repeat;
        this.connectTimeout = connectTimeout;
    }

    @Override
    public void run() {
        try {
            line = AudioSystem.getSourceDataLine(FORMAT);
            line.open(FORMAT, 32 * 1024);
            line.start();
            applyVolume();
            do {
                streamOnce();
            } while (running && repeat);
            status = "Stopped";
        } catch (Exception e) {
            status = "Audio error: " + e.getMessage();
            YtRadioMod.logger.error("Failed to open audio line", e);
        } finally {
            cleanup();
        }
    }

    private void streamOnce() {
        InputStream in = null;
        try {
            String base = serverUrl.trim().replaceAll("/+$", "");
            String full = base + "/pcm?v=" + URLEncoder.encode(youtubeUrl, "UTF-8");
            URL url = new URL(full);
            connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(connectTimeout);
            connection.setReadTimeout(connectTimeout);
            connection.setRequestProperty("User-Agent", "YtRadioMod/1.0");
            connection.connect();

            int code = connection.getResponseCode();
            if (code != 200) {
                status = "Server error " + code;
                return;
            }

            in = connection.getInputStream();
            status = "Playing";
            byte[] buf = new byte[8192];
            int read;
            while (running) {
                while (running && paused) {
                    sleepQuietly(50);
                }
                if (!running) {
                    break;
                }
                read = in.read(buf);
                if (read == -1) {
                    break;
                }
                line.write(buf, 0, read);
            }
        } catch (Exception e) {
            if (running) {
                status = "Stream error: " + e.getMessage();
                YtRadioMod.logger.warn("Radio stream error", e);
            }
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Exception ignored) {
                }
            }
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private void applyVolume() {
        if (line != null && line.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl gain = (FloatControl) line.getControl(FloatControl.Type.MASTER_GAIN);
            float v = Math.max(0.0001f, volume);
            float dB = (float) (Math.log10(v) * 20.0);
            dB = Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), dB));
            gain.setValue(dB);
        }
    }

    private void cleanup() {
        if (line != null) {
            try {
                line.drain();
            } catch (Exception ignored) {
            }
            try {
                line.stop();
                line.close();
            } catch (Exception ignored) {
            }
        }
    }

    private void sleepQuietly(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {
        }
    }

    public void setVolume(float v) {
        this.volume = v;
        applyVolume();
    }

    public void setRepeat(boolean r) {
        this.repeat = r;
    }

    public void setPaused(boolean p) {
        this.paused = p;
        if (line != null) {
            if (p) {
                line.stop();
            } else {
                line.start();
            }
        }
    }

    public boolean isPaused() {
        return paused;
    }

    public String getStatus() {
        return status;
    }

    public void stopPlayback() {
        running = false;
        paused = false;
        if (connection != null) {
            try {
                connection.disconnect();
            } catch (Exception ignored) {
            }
        }
        interrupt();
    }
}
