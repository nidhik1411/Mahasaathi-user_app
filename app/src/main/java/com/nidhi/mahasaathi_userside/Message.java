package com.nidhi.mahasaathi_userside;

public class Message {
    public enum Type {
        USER,
        BOT,
        CARD
    }

    public String text;
    public Type type;

    // Card fields
    public String cardTitle;
    public String cardSubtitle;
    public String cardActionUri;

    public Message(String text, Type type) {
        this.text = text;
        this.type = type;
    }
}
