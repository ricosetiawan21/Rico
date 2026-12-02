package model;

/**
 * Custom exception untuk input / pembayaran yang tidak valid.
 */
public class InputTidakValidException extends Exception {
    private static final long serialVersionUID = 1L;

    public InputTidakValidException(String pesan) {
        super(pesan);
    }
}
