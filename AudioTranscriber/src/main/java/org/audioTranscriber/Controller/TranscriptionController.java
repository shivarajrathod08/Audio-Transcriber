package org.audioTranscriber.Controller;

import org.springframework.ai.audio.transcription.AudioTranscriptionPrompt;
import org.springframework.ai.audio.transcription.AudioTranscriptionResponse;
import org.springframework.ai.openai.OpenAiAudioTranscriptionModel;
import org.springframework.ai.openai.OpenAiAudioTranscriptionOptions;
import org.springframework.ai.openai.api.OpenAiAudioApi;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@RestController
@RequestMapping("/api/transcribe")
public class TranscriptionController {

    private final OpenAiAudioTranscriptionModel transcriptionModel;

    /**
     * SUCCESS: Constructor Injection
     * Spring AI 1.1.2 auto-configures the OpenAiAudioTranscriptionModel bean
     * using the properties in your application.properties.
     */
    public TranscriptionController(OpenAiAudioTranscriptionModel transcriptionModel) {
        this.transcriptionModel = transcriptionModel;
    }

    @PostMapping
    public ResponseEntity<String> transcribeAudio(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body("File is empty.");
        }

        Path tempFilePath = null;
        try {
            // Create a temp file to store the upload
            tempFilePath = Files.createTempFile("audio-", file.getOriginalFilename());
            file.transferTo(tempFilePath.toFile());

            /**
             * SUCCESS: Updated Builder Syntax for Spring AI 1.1.2
             * Note the removal of "with" prefix.
             */
            OpenAiAudioTranscriptionOptions transcriptionOptions = OpenAiAudioTranscriptionOptions.builder()
                    .responseFormat(OpenAiAudioApi.TranscriptResponseFormat.TEXT) // Matches property: response-format
                    .language("en")
                    .temperature(0f)
                    .build();

            // Create the prompt with FileSystemResource
            FileSystemResource audioFileResource = new FileSystemResource(tempFilePath.toFile());
            AudioTranscriptionPrompt transcriptionRequest = new AudioTranscriptionPrompt(audioFileResource, transcriptionOptions);

            // Execute transcription
            AudioTranscriptionResponse response = transcriptionModel.call(transcriptionRequest);

            return ResponseEntity.ok(response.getResult().getOutput());

        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error processing file: " + e.getMessage());
        } finally {
            // Clean up resources
            if (tempFilePath != null) {
                try {
                    Files.deleteIfExists(tempFilePath);
                } catch (IOException ignored) {}
            }
        }
    }
}

