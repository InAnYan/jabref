package org.jabref.gui.ai.chat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import org.jabref.gui.DialogService;
import org.jabref.gui.testutils.JavaFxTest;
import org.jabref.logic.FilePreferences;
import org.jabref.logic.ai.ingestion.repositories.IngestedDocumentsRepository;
import org.jabref.logic.ai.ingestion.util.FileHasher;
import org.jabref.logic.ai.preferences.AiPreferences;
import org.jabref.logic.bibtex.FieldPreferences;
import org.jabref.model.ai.identifiers.FullBibEntry;
import org.jabref.model.database.BibDatabaseContext;
import org.jabref.model.entry.BibEntry;
import org.jabref.model.entry.BibEntryTypesManager;
import org.jabref.model.entry.LinkedFile;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@NullMarked
class AiChatStatusViewModelTest extends JavaFxTest {

    @Test
    void alreadyIngestedFilesAppearInIngestionStatuses(@TempDir Path tempDir) throws Exception {
        Path pdfFile = tempDir.resolve("paper.pdf");
        Files.writeString(pdfFile, "dummy pdf content");
        String hash = FileHasher.computeHash(pdfFile).orElseThrow();

        IngestedDocumentsRepository repository = mock(IngestedDocumentsRepository.class);
        when(repository.isDocumentIngested(hash)).thenReturn(true);

        FilePreferences filePreferences = mock(FilePreferences.class);
        AiChatStatusViewModel viewModel = new AiChatStatusViewModel(
                AiPreferences.getDefault(),
                filePreferences,
                mock(FieldPreferences.class),
                mock(BibEntryTypesManager.class),
                mock(DialogService.class),
                repository
        );

        BibEntry entry = new BibEntry().withFiles(List.of(new LinkedFile("Paper", pdfFile, "PDF")));
        ObservableList<FullBibEntry> entries = FXCollections.observableArrayList(
                new FullBibEntry(new BibDatabaseContext(), entry)
        );
        interact(() -> viewModel.entriesProperty().set(entries));

        assertEquals(1, viewModel.getIngestionStatuses().size());
        assertEquals(AiChatStatusViewModel.FileStatus.INGESTED, viewModel.getIngestionStatuses().getFirst().getStatus());
    }
}
