package com.notiflow.identity.domain;

import com.notiflow.shared.InvalidRequestException;

import java.util.regex.Pattern;

public record GmailAccount(String address, String appPassword) {

    private static final Pattern ADDRESS =
            Pattern.compile("(?=.{1,254}$)[^\\s@,;:<>()\"]+@[^\\s@,;:<>()\"]+\\.[^\\s@,;:<>()\"]+");
    private static final Pattern APP_PASSWORD = Pattern.compile("[A-Za-z]{16}");

    /** Google shows the app password in groups of four letters, so spaces are removed. */
    public GmailAccount {
        if (address == null || appPassword == null) {
            throw new InvalidRequestException("Send the Gmail address and the app password together");
        }
        appPassword = appPassword.replaceAll("\\s", "");
        if (!ADDRESS.matcher(address).matches()) {
            throw new InvalidRequestException("Invalid Gmail address");
        }
        if (!APP_PASSWORD.matcher(appPassword).matches()) {
            throw new InvalidRequestException("A Gmail app password has 16 letters");
        }
    }

    static GmailAccount fromCredential(String credential) {
        String[] parts = credential.split(":", 2);
        return new GmailAccount(parts[0], parts[1]);
    }

    String toCredential() {
        return address + ":" + appPassword;
    }

    @Override
    public String toString() {
        return "GmailAccount[address=%s]".formatted(address);
    }
}
