package com.devin.ytradio.client.gui;

import java.io.IOException;
import java.util.List;

import org.lwjgl.input.Keyboard;

import com.devin.ytradio.client.RadioManager;
import com.devin.ytradio.client.Station;
import com.devin.ytradio.config.ModConfig;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.client.config.GuiSlider;
import net.minecraftforge.fml.client.config.GuiSlider.ISlider;

public class GuiRadio extends GuiScreen implements ISlider {

    private static final int ID_PLAY_URL = 1;
    private static final int ID_TURN_ON = 2;
    private static final int ID_STOP = 3;
    private static final int ID_PAUSE = 4;
    private static final int ID_REPEAT = 5;
    private static final int ID_VOLUME = 6;
    private static final int ID_STATION_BASE = 100;

    private GuiTextField urlField;
    private GuiButton pauseButton;
    private GuiButton repeatButton;
    private List<Station> stations;

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        this.buttonList.clear();
        this.stations = Station.parseAll();

        int cx = this.width / 2;
        int top = 36;

        urlField = new GuiTextField(0, this.fontRenderer, cx - 150, top, 300, 18);
        urlField.setMaxStringLength(500);
        urlField.setFocused(true);

        int row = top + 24;
        this.addButton(new GuiButton(ID_PLAY_URL, cx - 150, row, 145, 20, I18n.format("gui.ytradio.play_url")));
        this.addButton(new GuiButton(ID_TURN_ON, cx + 5, row, 145, 20, I18n.format("gui.ytradio.turn_on")));

        row += 24;
        pauseButton = this.addButton(new GuiButton(ID_PAUSE, cx - 150, row, 95, 20, pauseLabel()));
        this.addButton(new GuiButton(ID_STOP, cx - 50, row, 95, 20, I18n.format("gui.ytradio.stop")));
        repeatButton = this.addButton(new GuiButton(ID_REPEAT, cx + 50, row, 100, 20, repeatLabel()));

        row += 24;
        GuiSlider volume = new GuiSlider(ID_VOLUME, cx - 150, row, 300, 20,
            I18n.format("gui.ytradio.volume") + ": ", "%", 0, 100,
            ModConfig.volume * 100.0, false, true, this);
        this.addButton(volume);

        row += 30;
        int i = 0;
        for (Station station : stations) {
            this.addButton(new GuiButton(ID_STATION_BASE + i, cx - 150, row, 300, 20,
                I18n.format("gui.ytradio.station") + ": " + station.name));
            row += 22;
            i++;
            if (i >= 6) {
                break;
            }
        }
    }

    private String pauseLabel() {
        return RadioManager.isPaused()
            ? I18n.format("gui.ytradio.resume")
            : I18n.format("gui.ytradio.pause");
    }

    private String repeatLabel() {
        return I18n.format("gui.ytradio.repeat") + ": "
            + (ModConfig.repeat ? I18n.format("gui.ytradio.on") : I18n.format("gui.ytradio.off"));
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        switch (button.id) {
            case ID_PLAY_URL: {
                String url = urlField.getText().trim();
                if (!url.isEmpty()) {
                    RadioManager.play(url, url);
                }
                break;
            }
            case ID_TURN_ON: {
                Station def = Station.getDefault();
                if (def != null) {
                    RadioManager.play(def.name, def.url);
                }
                break;
            }
            case ID_STOP:
                RadioManager.stop();
                break;
            case ID_PAUSE:
                RadioManager.togglePause();
                pauseButton.displayString = pauseLabel();
                break;
            case ID_REPEAT:
                ModConfig.repeat = !ModConfig.repeat;
                RadioManager.setRepeat(ModConfig.repeat);
                ModConfig.save();
                repeatButton.displayString = repeatLabel();
                break;
            default:
                int idx = button.id - ID_STATION_BASE;
                if (idx >= 0 && stations != null && idx < stations.size()) {
                    Station s = stations.get(idx);
                    RadioManager.play(s.name, s.url);
                }
                break;
        }
    }

    @Override
    public void onChangeSliderValue(GuiSlider slider) {
        if (slider.id == ID_VOLUME) {
            double v = slider.getValue() / 100.0;
            ModConfig.volume = v;
            RadioManager.setVolume((float) v);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        urlField.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (urlField.isFocused() && keyCode == Keyboard.KEY_RETURN) {
            String url = urlField.getText().trim();
            if (!url.isEmpty()) {
                RadioManager.play(url, url);
            }
            return;
        }
        if (urlField.textboxKeyTyped(typedChar, keyCode)) {
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void updateScreen() {
        urlField.updateCursorCounter();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        int cx = this.width / 2;

        this.drawCenteredString(this.fontRenderer, I18n.format("gui.ytradio.title"), cx, 12, 0xFFFFFF);
        this.drawString(this.fontRenderer, I18n.format("gui.ytradio.url_hint"), cx - 150, 26, 0xA0A0A0);
        urlField.drawTextBox();

        super.drawScreen(mouseX, mouseY, partialTicks);

        String status = I18n.format("gui.ytradio.status") + ": " + RadioManager.getStatus();
        String now = RadioManager.getCurrentName();
        if (now != null && !now.isEmpty()) {
            status += "  [" + now + "]";
        }
        this.drawCenteredString(this.fontRenderer, status, cx, this.height - 20, 0x80FF80);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        ModConfig.save();
    }
}
