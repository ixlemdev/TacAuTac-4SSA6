package com.tacautac.seance.entity;

public enum FormatAudio {
    WEBM("audio/webm"), OGG("audio/ogg"), WAV("audio/wav"), MP3("audio/mpeg");

    private final String typeMime;

    FormatAudio(String typeMime) {
        this.typeMime = typeMime;
    }

    public String typeMime() {
        return typeMime;
    }
}
