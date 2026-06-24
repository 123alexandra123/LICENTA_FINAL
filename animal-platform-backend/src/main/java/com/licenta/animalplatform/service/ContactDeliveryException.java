package com.licenta.animalplatform.service;

/**
 * semnalează faptul că mesajul din formularul de contact nu a putut fi livrat
 */
public class ContactDeliveryException extends RuntimeException {

    /**
     * construiește o instanță de ContactDeliveryException și inițializează datele de care aceasta are nevoie
     */
    public ContactDeliveryException(String message, Throwable cause) {
        super(message, cause);
    }
}
