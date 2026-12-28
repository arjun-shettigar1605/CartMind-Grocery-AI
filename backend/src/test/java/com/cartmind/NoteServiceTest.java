package com.cartmind;

import com.cartmind.dto.NoteRequest;
import com.cartmind.dto.NoteResponse;
import com.cartmind.entity.Note;
import com.cartmind.entity.User;
import com.cartmind.repository.NoteRepository;
import com.cartmind.repository.UserRepository;
import com.cartmind.service.NoteService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NoteServiceTest {

    @Mock
    NoteRepository noteRepository;

    @Mock
    UserRepository userRepository;

    @InjectMocks
    NoteService noteService;

    private User user(Long id, String email) {
        User u = new User(email, "encoded-pass", "Test User");
        u.setId(id);
        return u;
    }

    private NoteRequest request(String title, String content) {
        NoteRequest req = new NoteRequest();
        req.setTitle(title);
        req.setRawContent(content);
        return req;
    }

    @Test
    void createNoteSavesForRightUserAndReturnsResponse() {
        User owner = user(6L, "owner@example.com");
        when(userRepository.findById(6L)).thenReturn(Optional.of(owner));
        when(noteRepository.save(any(Note.class))).thenAnswer(inv -> {
            Note n = inv.getArgument(0);
            n.setId(42L);
            return n;
        });

        NoteResponse response = noteService.createNote(6L, request("Weekly Groceries", "2L milk, 1 loaf bread"));

        ArgumentCaptor<Note> captor = ArgumentCaptor.forClass(Note.class);
        verify(noteRepository).save(captor.capture());
        assertThat(captor.getValue().getUser()).isSameAs(owner);
        assertThat(captor.getValue().getTitle()).isEqualTo("Weekly Groceries");
        assertThat(captor.getValue().getRawContent()).isEqualTo("2L milk, 1 loaf bread");

        assertThat(response.getId()).isEqualTo(42L);
        assertThat(response.getTitle()).isEqualTo("Weekly Groceries");
        assertThat(response.getRawContent()).isEqualTo("2L milk, 1 loaf bread");
        assertThat(response.isArchived()).isFalse();
    }

    @Test
    void updateNoteWithUnknownIdThrowsIllegalArgumentException() {
        when(noteRepository.findByIdAndUserId(999L, 6L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> noteService.updateNote(6L, 999L, request("Updated", "Eggs")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Note not found");

        verify(noteRepository, never()).save(any());
    }

    @Test
    void deleteNoteBelongingToAnotherUserThrowsAndNeverDeletes() {
        when(noteRepository.findByIdAndUserId(10L, 99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> noteService.deleteNote(99L, 10L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("access denied");

        verify(noteRepository, never()).delete(any());
    }

    @Test
    void getUserNotesMapsEntitiesToResponses() {
        User owner = user(6L, "owner@example.com");
        Note first = new Note(owner, "Breakfast", "Oats, bananas");
        first.setId(1L);
        Note second = new Note(owner, "Dinner", "Paneer, tomatoes");
        second.setId(2L);

        when(noteRepository.findByUserIdAndIsArchivedOrderByUpdatedAtDesc(6L, false))
                .thenReturn(List.of(first, second));

        List<NoteResponse> responses = noteService.getUserNotes(6L);

        assertThat(responses).hasSize(2);
        assertThat(responses.get(0).getId()).isEqualTo(1L);
        assertThat(responses.get(0).getTitle()).isEqualTo("Breakfast");
        assertThat(responses.get(0).getRawContent()).isEqualTo("Oats, bananas");
        assertThat(responses.get(0).isArchived()).isFalse();
        assertThat(responses.get(1).getId()).isEqualTo(2L);
        assertThat(responses.get(1).getTitle()).isEqualTo("Dinner");
    }
}