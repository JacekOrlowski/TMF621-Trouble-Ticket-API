package tmf621.ticket.application.result;

import tmf621.ticket.domain.model.Note;
import tmf621.ticket.domain.valueobject.NoteId;

import java.time.Instant;

public record NoteResult(NoteId id, String author, String text, Instant date) {
    public static NoteResult from(Note note) {
        return new NoteResult(note.id(), note.author(), note.text(), note.date());
    }
}
