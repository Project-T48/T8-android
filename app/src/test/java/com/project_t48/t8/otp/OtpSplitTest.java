package com.project_t48.t8.otp;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.List;

/** A pasted code fills the boxes of the code view in turn, and only with what they accept. */
public class OtpSplitTest {

    @Test
    public void aPastedCodeKeepsItsDigitsOnly() {
        assertEquals("123456", OtpSplit.accepted(" 123 456\n", false));
        assertEquals("123456", OtpSplit.accepted("12-34-56", false));
        assertEquals("", OtpSplit.accepted("abc", false));
        assertEquals("", OtpSplit.accepted(null, false));
    }

    @Test
    public void everyCharacterButSpacesWhenAllAreAccepted() {
        assertEquals("AB-12", OtpSplit.accepted(" AB -12 ", true));
    }

    @Test
    public void theTextIsCutBoxByBox() {
        assertEquals(List.of("1", "2", "3", "4", "5", "6"), OtpSplit.spread("123456", 6, 1));
        assertEquals(List.of("12", "34", "5"), OtpSplit.spread("12345", 3, 2));
    }

    @Test
    public void whatDoesNotFitIsDroppedAndNoBoxIsListedPastTheText() {
        assertEquals(List.of("1", "2"), OtpSplit.spread("12345678", 2, 1));
        assertEquals(List.of("7", "8"), OtpSplit.spread("78", 5, 1));
        assertEquals(List.of(), OtpSplit.spread("", 6, 1));
        assertEquals(List.of(), OtpSplit.spread("123", 6, 0));
    }

    /** The login sends a code of T10's length: the view is built for six boxes of one digit. */
    @Test
    public void theLoginAsksForSixDigits() {
        assertEquals(6, com.project_t48.t8.fragment.RestLoginFlow.OTP_LENGTH);
    }
}
