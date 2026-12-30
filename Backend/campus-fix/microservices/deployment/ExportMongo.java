import com.mongodb.ReadConcern;
import com.mongodb.ReadPreference;
import com.mongodb.TransactionOptions;
import com.mongodb.client.MongoClients;
import org.bson.Document;
import org.bson.json.JsonMode;
import org.bson.json.JsonWriterSettings;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

/** Read-only snapshot; Extended JSON preserves dates, Long IDs and Decimal128 values. */
public class ExportMongo {
    public static void main(String[] args) throws Exception {
        if (args.length != 3) throw new IllegalArgumentException("URI database output-directory");
        var directory = Path.of(args[2]);
        Files.createDirectories(directory);
        var extended = JsonWriterSettings.builder().outputMode(JsonMode.EXTENDED).build();
        var relaxed = JsonWriterSettings.builder().outputMode(JsonMode.RELAXED).indent(true).build();
        var collections = new ArrayList<Document>();
        try (var client = MongoClients.create(args[0]); var session = client.startSession()) {
            var database = client.getDatabase(args[1]);
            var names = database.listCollectionNames().into(new ArrayList<String>());
            names.removeIf(name -> name.startsWith("system."));
            names.sort(String::compareTo);
            for (var name : names) {
                if (!name.matches("[a-zA-Z0-9_-]+")) throw new IllegalArgumentException("Collection: " + name);
                collections.add(new Document("name", name).append("file", name + ".jsonl")
                        .append("indexes", database.getCollection(name).listIndexes().into(new ArrayList<Document>())));
            }
            session.startTransaction(TransactionOptions.builder()
                    .readConcern(ReadConcern.SNAPSHOT).readPreference(ReadPreference.primary()).build());
            try {
                for (var collection : collections) {
                    long count = 0;
                    try (var writer = Files.newBufferedWriter(directory.resolve(collection.getString("file")), StandardCharsets.UTF_8);
                         var cursor = database.getCollection(collection.getString("name"))
                                 .find(session).sort(new Document("_id", 1)).iterator()) {
                        while (cursor.hasNext()) {
                            writer.write(cursor.next().toJson(extended));
                            writer.write('\n');
                            count++;
                        }
                    }
                    collection.append("documents", count);
                    System.out.println(collection.getString("name") + ": " + count + " documents");
                }
                session.commitTransaction();
            } catch (Exception error) {
                if (session.hasActiveTransaction()) session.abortTransaction();
                throw error;
            }
        }
        var catalog = new Document("database", args[1]).append("collections", collections);
        Files.writeString(directory.resolve("catalog.json"), catalog.toJson(relaxed) + "\n", StandardCharsets.UTF_8);
    }
}
