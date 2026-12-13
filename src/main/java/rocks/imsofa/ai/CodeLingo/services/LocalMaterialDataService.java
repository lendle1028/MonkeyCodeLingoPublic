package rocks.imsofa.ai.CodeLingo.services;

import org.apache.commons.io.FileUtils;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import rocks.imsofa.ai.CodeLingo.entities.Config;
import rocks.imsofa.ai.puppychatter.rag.Chunk;
import rocks.imsofa.ai.puppychatter.rag.TextChunk;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Loads learning material from local files instead of a database.
 *
 * Expected layout (the topic directory name is the URL-safe Base64 encoding of the topic):
 *
 * <pre>
 * {MATERIAL_DIR}/{language}/{base64url(topic)}/learning_material.md   (default)
 * {MATERIAL_DIR}/{language}/{base64url(topic)}/{level}.md             (optional, level specific)
 * </pre>
 *
 * If the Base64 directory cannot be found, the directory names are decoded and
 * compared with the requested topic as a fallback.
 */
@Service
public class LocalMaterialDataService {
    @Autowired
    private Config config;

    public List<Chunk> getMaterialData(String language, String topic, int level) throws Exception {
        List<Chunk> chunks = new ArrayList<>();
        String baseDir = config.getMaterialDir();
        File languageDir = new File(baseDir, language);

        String topicKey = Base64.getUrlEncoder().encodeToString(topic.getBytes(StandardCharsets.UTF_8));
        File topicDir = new File(languageDir, topicKey);

        File materialFile = new File(topicDir, level + ".md");
        if (!materialFile.exists()) {
            materialFile = new File(topicDir, "learning_material.md");
        }
        if (!materialFile.exists()) {
            materialFile = findByDecodedTopic(languageDir, topic);
        }

        if (materialFile == null || !materialFile.exists()) {
            LogFactory.getLog(getClass()).warn("no local learning material found for language=" + language
                    + ", topic=" + topic + ", level=" + level + " under " + topicDir);
            return chunks;
        }

        String content = FileUtils.readFileToString(materialFile, StandardCharsets.UTF_8);
        if (content != null && !content.isBlank()) {
            LogFactory.getLog(getClass()).info("loaded local learning material from " + materialFile.getPath());
            chunks.add(new TextChunk(content));
        }
        return chunks;
    }

    private File findByDecodedTopic(File languageDir, String topic) {
        if (languageDir == null || !languageDir.isDirectory()) {
            return null;
        }
        File[] topicDirs = languageDir.listFiles(File::isDirectory);
        if (topicDirs == null) {
            return null;
        }
        for (File dir : topicDirs) {
            try {
                String decoded = new String(Base64.getUrlDecoder().decode(dir.getName()), StandardCharsets.UTF_8);
                if (decoded.equals(topic)) {
                    File materialFile = new File(dir, "learning_material.md");
                    if (materialFile.exists()) {
                        return materialFile;
                    }
                }
            } catch (IllegalArgumentException ignored) {
                // not a Base64 directory name, skip it
            }
        }
        return null;
    }
}
