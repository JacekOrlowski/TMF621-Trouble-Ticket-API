package tmf621.ticket.domain.model;

import tmf621.ticket.domain.valueobject.NoteId;

import java.time.Instant;
import java.util.Objects;

public final class Note {
    private final NoteId id;
    private final String author;
    private final String text;
    private final Instant date;

    public Note(NoteId id, String author, String text, Instant date) {
        this.id = Objects.requireNonNull(id, "id");
        this.author = author;
        if (text == null || text.matches("\\s*")) {
            throw new IllegalArgumentException("Note text is required");
        }
        this.text = text;
        this.date = Objects.requireNonNull(date, "date");
    }

    public NoteId id() {
        return id;
    }

    public String author() {
        return author;
    }

    public String text() {
        return text;
    }

    public Instant date() {
        return date;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Note note && id.equals(note.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
