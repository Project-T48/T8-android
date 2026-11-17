package com.project_t48.t8.instances;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.model.modelMediaContentRead;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.modelMedia;
import com.projectt48.T6.model.modelMediaSend;
import com.projectt48.T6.model.modelMessageGroup;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/** The media of a message of another instance: its images shown, the rest named. */
public class InstanceMediaTest {

    private static modelMediaSend send(String name, String extension, enumRefMedia type) {
        final modelMedia media = new modelMedia();
        media.setName(name);
        media.setPath("RessourceUser/u1/ressources_Group_g1/media_message_m1/" + name);
        media.setExtension(extension);
        media.setMediaType(type);
        media.setSize(3L);
        final modelMediaSend send = new modelMediaSend();
        send.setMediaSelectedBrut(media);
        send.setIdSend("s1");
        return send;
    }

    private static modelMessageGroup message(List<modelMediaSend> sends) {
        final modelMessageGroup message = new modelMessageGroup();
        message.setIdUser("u1");
        message.setIdGroup("g1");
        message.setIdMessage("m1");
        message.setMediaSends(new ArrayList<>(sends));
        return message;
    }

    @Test
    public void theImagesAreShownAndTheRestNamed() {
        final InstanceMedia.Split split = InstanceMedia.of(message(List.of(
                send("photo.jpg", ".jpg", enumRefMedia.simpleImage),
                send("clip.mp4", ".mp4", enumRefMedia.simpleVideo),
                send("voice.mp3", ".mp3", enumRefMedia.simpleSound))));
        assertEquals(List.of("RessourceUser/u1/ressources_Group_g1/media_message_m1/photo.jpg"), split.images());
        assertEquals(2, split.others().size());
        assertEquals(modelMediaContentRead.TYPE_VIDEO, split.others().get(0).getType());
        assertEquals("clip.mp4", split.others().get(0).getName());
        assertEquals(modelMediaContentRead.TYPE_SOUND, split.others().get(1).getType());
    }

    @Test
    public void aTextMessageHasNoMedia() {
        assertTrue(InstanceMedia.of(message(List.of())).isEmpty());
        assertTrue(InstanceMedia.of(null).isEmpty());
    }
}
