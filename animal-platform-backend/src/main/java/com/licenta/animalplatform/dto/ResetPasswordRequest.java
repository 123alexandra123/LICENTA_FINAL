package com.licenta.animalplatform.dto;

/**
 * contine tokenul de recuperare si parola noua aleasa de utilizator
 */
public class ResetPasswordRequest {
    private String token;
    private String newPassword;

    /**
     * ofera acces la tokenul primit pentru resetarea parolei
     *
     * @return tokenul de resetare primit din link
     */
    public String getToken() {
        return token;
    }

    /**
     * actualizeaza tokenul primit pentru resetarea parolei
     *
     * @param token tokenul de resetare trimis din formular
     */
    public void setToken(String token) {
        this.token = token;
    }

    /**
     * ofera acces la parola noua aleasa de utilizator
     *
     * @return parola noua care va fi salvata dupa validarea tokenului
     */
    public String getNewPassword() {
        return newPassword;
    }

    /**
     * actualizeaza parola noua aleasa de utilizator
     *
     * @param newPassword parola noua trimisa din formular
     */
    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }
}
