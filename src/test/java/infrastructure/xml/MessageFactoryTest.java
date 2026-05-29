package infrastructure.xml;

import com.adriano.sqsxmlmessaging.infrastructure.exception.ErrorMessageService;
import com.adriano.sqsxmlmessaging.infrastructure.exception.MessageProcessingException;
import com.adriano.sqsxmlmessaging.infrastructure.xml.MessageFactory;
import com.thoughtworks.xstream.XStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Regression test for the bug fixed in commit 7724431f.
 *
 * Before the fix, a catch-all {@code catch (Exception e)} block in
 * {@link MessageFactory#dispatchMessage} wrapped every non-{@link MessageProcessingException}
 * in a new {@code MessageProcessingException(UNEXPECTED_ERROR)} without preserving the
 * original exception as the cause. This masked the real error, making it impossible for
 * callers to determine what actually went wrong.
 *
 * The fix removed the {@code catch (Exception e)} block so that unexpected exceptions
 * propagate with their original type and message intact.
 */
@ExtendWith(MockitoExtension.class)
class MessageFactoryTest {

    @Mock
    private XStream xstream;

    @Mock
    private ErrorMessageService errorMessageService;

    private MessageFactory messageFactory;

    @BeforeEach
    void setUp() {
        messageFactory = new MessageFactory(xstream, Collections.emptyList(), errorMessageService);
    }

    @Test
    @DisplayName("Regression 7724431f: non-MPE exception must not be masked as MessageProcessingException")
    void dispatchMessage_withUnknownMessageType_shouldNotMaskOriginalException() {
        Object unknownMessage = new UnknownMessageType();
        String dummyXml = "<unknown/>";

        IllegalArgumentException thrown = assertThrows(
                IllegalArgumentException.class,
                () -> messageFactory.dispatchMessage(unknownMessage, dummyXml),
                "Expected the original IllegalArgumentException to propagate, "
                        + "but it was masked by a catch-all into MessageProcessingException"
        );

        assertEquals("MessageDatatype não encontrada", thrown.getMessage());
    }

    @Test
    @DisplayName("Regression 7724431f: original exception type is preserved, not wrapped as UNEXPECTED_ERROR")
    void dispatchMessage_withUnknownMessageType_shouldNotThrowMessageProcessingException() {
        Object unknownMessage = new UnknownMessageType();
        String dummyXml = "<unknown/>";

        try {
            messageFactory.dispatchMessage(unknownMessage, dummyXml);
        } catch (MessageProcessingException e) {
            throw new AssertionError(
                    "Original exception was masked: expected IllegalArgumentException "
                            + "but got MessageProcessingException with code: " + e.getErrorCode(), e);
        } catch (IllegalArgumentException e) {
            assertEquals("MessageDatatype não encontrada", e.getMessage());
        }
    }

    private static class UnknownMessageType {}
}
