package com.agrelius.placementeval.io;

import com.agrelius.placementeval.concurrency.AutosaveSnapshot;
import com.agrelius.placementeval.domain.AttemptResponse;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Binary attempt snapshot store using explicit BufferedOutputStream/FileOutputStream
 * and BufferedInputStream/FileInputStream pipelines for offline resilience.
 */
public final class OfflineSnapshotStore {

    private static final byte[] MAGIC_HEADER = "MPE1".getBytes(StandardCharsets.US_ASCII);
    private static final int FORMAT_VERSION = 1;

    public void writeSnapshot(File targetFile, AutosaveSnapshot snapshot) throws IOException {
        Objects.requireNonNull(targetFile, "targetFile must not be null");
        Objects.requireNonNull(snapshot, "snapshot must not be null");
        File parent = targetFile.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs() && !parent.isDirectory()) {
            throw new IOException("Unable to create snapshot directory: " + parent);
        }

        try (FileOutputStream fos = new FileOutputStream(targetFile);
             BufferedOutputStream bos = new BufferedOutputStream(fos);
             DataOutputStream out = new DataOutputStream(bos)) {
            out.write(MAGIC_HEADER);
            out.writeInt(FORMAT_VERSION);
            writeUuid(out, snapshot.attemptId());
            writeUuid(out, snapshot.userId());
            writeUuid(out, snapshot.blueprintId());
            out.writeInt(snapshot.elapsedSeconds());
            out.writeLong(snapshot.capturedAt().toEpochMilli());

            List<AttemptResponse> responses = snapshot.responses();
            out.writeInt(responses.size());
            for (AttemptResponse response : responses) {
                writeUuid(out, response.id());
                writeUuid(out, response.questionId());
                out.writeBoolean(response.selectedOptionId() != null);
                if (response.selectedOptionId() != null) {
                    writeUuid(out, response.selectedOptionId());
                }
                out.writeBoolean(response.rawTextAnswer() != null);
                if (response.rawTextAnswer() != null) {
                    out.writeUTF(response.rawTextAnswer());
                }
                out.writeDouble(response.earnedWeight());
                out.writeDouble(response.maxWeight());
                out.writeInt(response.timeSpentSeconds());
                out.writeBoolean(response.flagged());
            }
            out.flush();
        }
    }

    public AutosaveSnapshot readSnapshot(File sourceFile) throws IOException {
        Objects.requireNonNull(sourceFile, "sourceFile must not be null");
        if (!sourceFile.exists()) {
            throw new IOException("Snapshot file does not exist: " + sourceFile);
        }

        try (FileInputStream fis = new FileInputStream(sourceFile);
             BufferedInputStream bis = new BufferedInputStream(fis);
             DataInputStream in = new DataInputStream(bis)) {
            byte[] magic = in.readNBytes(MAGIC_HEADER.length);
            if (magic.length != MAGIC_HEADER.length) {
                throw new IOException("Truncated snapshot header");
            }
            for (int i = 0; i < MAGIC_HEADER.length; i++) {
                if (magic[i] != MAGIC_HEADER[i]) {
                    throw new IOException("Invalid snapshot magic header");
                }
            }
            int version = in.readInt();
            if (version != FORMAT_VERSION) {
                throw new IOException("Unsupported snapshot version: " + version);
            }

            UUID attemptId = readUuid(in);
            UUID userId = readUuid(in);
            UUID blueprintId = readUuid(in);
            int elapsedSeconds = in.readInt();
            Instant capturedAt = Instant.ofEpochMilli(in.readLong());

            int count = in.readInt();
            if (count < 0 || count > 10_000) {
                throw new IOException("Corrupt response count in snapshot: " + count);
            }
            List<AttemptResponse> responses = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                UUID responseId = readUuid(in);
                UUID questionId = readUuid(in);
                UUID selectedOptionId = in.readBoolean() ? readUuid(in) : null;
                String rawTextAnswer = in.readBoolean() ? in.readUTF() : null;
                double earnedWeight = in.readDouble();
                double maxWeight = in.readDouble();
                int timeSpentSeconds = in.readInt();
                boolean flagged = in.readBoolean();
                responses.add(new AttemptResponse(
                        responseId, attemptId, questionId, selectedOptionId, rawTextAnswer,
                        earnedWeight, maxWeight, timeSpentSeconds, flagged
                ));
            }
            return new AutosaveSnapshot(attemptId, userId, blueprintId, elapsedSeconds, responses, capturedAt);
        }
    }

    private static void writeUuid(DataOutputStream out, UUID id) throws IOException {
        out.writeLong(id.getMostSignificantBits());
        out.writeLong(id.getLeastSignificantBits());
    }

    private static UUID readUuid(DataInputStream in) throws IOException {
        return new UUID(in.readLong(), in.readLong());
    }
}
