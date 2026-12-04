package com.ticks.file.controller;

import com.ticks.file.command.file.CreateFolderCommand;
import com.ticks.file.command.file.DeleteFileItemCommand;
import com.ticks.file.command.file.GetFileItemCommand;
import com.ticks.file.command.file.UpdateFileItemCommand;
import com.ticks.file.command.file.UploadFileCommand;
import com.ticks.file.exception.NotFoundException;
import com.ticks.file.service.FileItemService;
import com.ticks.file.service.StoredObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FileItemControllerTest {

    @Mock
    private UploadFileCommand uploadFileCommand;

    @Mock
    private CreateFolderCommand createFolderCommand;

    @Mock
    private GetFileItemCommand getFileItemCommand;

    @Mock
    private UpdateFileItemCommand updateFileItemCommand;

    @Mock
    private DeleteFileItemCommand deleteFileItemCommand;

    @Mock
    private FileItemService fileItemService;

    private FileItemController controller;

    @BeforeEach
    void setUp() {
        controller = new FileItemController(uploadFileCommand, createFolderCommand,
                getFileItemCommand, updateFileItemCommand, deleteFileItemCommand, fileItemService);
    }

    @Test
    void streamsContentInline() throws Exception {
        StoredObject object = new StoredObject("photo.png", "image/png", 5,
                new ByteArrayInputStream("hello".getBytes(StandardCharsets.UTF_8)));
        UUID id = UUID.randomUUID();
        when(fileItemService.loadContent(id)).thenReturn(object);

        ResponseEntity<StreamingResponseBody> response = controller.getContent(id);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.IMAGE_PNG);
        assertThat(response.getHeaders().getContentLength()).isEqualTo(5);
        assertThat(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION)).startsWith("inline;");

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        response.getBody().writeTo(out);
        assertThat(out.toString(StandardCharsets.UTF_8)).isEqualTo("hello");
    }

    @Test
    void streamsDownloadWithAttachmentDisposition() {
        StoredObject object = new StoredObject("report.pdf", "application/pdf", 4,
                new ByteArrayInputStream("data".getBytes(StandardCharsets.UTF_8)));
        UUID id = UUID.randomUUID();
        when(fileItemService.loadContent(id)).thenReturn(object);

        ResponseEntity<StreamingResponseBody> response = controller.download(id);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PDF);
        assertThat(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION)).startsWith("attachment;");
    }

    @Test
    void fallsBackToOctetStreamWhenContentTypeIsUnparseable() {
        StoredObject object = new StoredObject("odd.bin", "not a mime!!", 0,
                new ByteArrayInputStream(new byte[0]));
        UUID id = UUID.randomUUID();
        when(fileItemService.loadContent(id)).thenReturn(object);

        ResponseEntity<StreamingResponseBody> response = controller.getContent(id);

        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_OCTET_STREAM);
    }

    @Test
    void fallsBackToOctetStreamWhenContentTypeIsMissing() {
        StoredObject object = new StoredObject("no-type.bin", null, 0,
                new ByteArrayInputStream(new byte[0]));
        UUID id = UUID.randomUUID();
        when(fileItemService.loadContent(id)).thenReturn(object);

        ResponseEntity<StreamingResponseBody> response = controller.getContent(id);

        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_OCTET_STREAM);
    }

    @Test
    void usesFileNameFallbackForContentDisposition() {
        StoredObject object = new StoredObject(null, "application/octet-stream", 0,
                new ByteArrayInputStream(new byte[0]));
        UUID id = UUID.randomUUID();
        when(fileItemService.loadContent(id)).thenReturn(object);

        ResponseEntity<StreamingResponseBody> response = controller.download(id);

        assertThat(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION))
                .startsWith("attachment; filename=\"file\";");
    }

    @Test
    void sanitizesFileNameInContentDisposition() {
        StoredObject object = new StoredObject("my file: ä.txt", "application/pdf", 4,
                new ByteArrayInputStream("data".getBytes(StandardCharsets.UTF_8)));
        UUID id = UUID.randomUUID();
        when(fileItemService.loadContent(id)).thenReturn(object);

        ResponseEntity<StreamingResponseBody> response = controller.download(id);

        String disposition = response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION);
        assertThat(disposition).startsWith("attachment; filename=\"my_file___.txt\";");
        assertThat(disposition).contains("filename*=UTF-8''" + "my%20file%3A%20%C3%A4.txt");
    }

    @Test
    void propagatesNotFoundWhenContentMissing() {
        UUID id = UUID.randomUUID();
        when(fileItemService.loadContent(id)).thenThrow(new NotFoundException("error.file.not_found", id));

        assertThatThrownBy(() -> controller.getContent(id))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("error.file.not_found");
    }
}