package com.licenta.animalplatform.service;

/**
 * semnaleaza faptul ca mesajul din formularul de contact nu a putut fi livrat
 */
public class ContactDeliveryException extends RuntimeException {

    /**
     * construieste o instanta de ContactDeliveryException si initializeaza datele de care aceasta are nevoie
     *
     * @param message mesajul care explica de ce livrarea emailului a esuat
     * @param cause eroarea initiala care a dus la esecul trimiterii
     */
    public ContactDeliveryException(String message, Throwable cause) {
        super(message, cause);
    }
}
