package com.project_t48.t8.fonction;

/**
 * The type Fonction secure data for sql.
 */
public class fonctionSecureDataForSQL {

    /**
     * The Cancel for protected.
     */
    private final CancelForProtected CancelForProtected;
    /**
     * The Display error.
     */
    private final displayError displayError;

    /**
     * Instantiates a new Fonction secure data for sql.
     *
     * @param CancelForProtected the cancelProtect for protected
     * @param displayError       the display error
     */
    public fonctionSecureDataForSQL(CancelForProtected CancelForProtected, displayError displayError) {
        this.CancelForProtected = CancelForProtected;
        this.displayError = displayError;
    }

    /**
     * The interface Cancel for protected.
     */
    public interface CancelForProtected {
        /**
         * Cancel.
         */
        void cancelProtect();
    }

    /**
     * The interface Display error.
     */
    public interface displayError {

        void DisplayError(String message);
    }
}
