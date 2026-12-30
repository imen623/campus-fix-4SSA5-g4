// Run with mongosh, after replica-set initialization and before GreenCampus starts.
const fs = require('fs');
const catalog = JSON.parse(fs.readFileSync('/seed/mongodb/catalog.json', 'utf8'));
const target = db.getSiblingDB(catalog.database);
let populated = false;
for (const name of target.getCollectionNames()) {
  if (!name.startsWith('system.') && target.getCollection(name).findOne() !== null) {
    populated = true;
    break;
  }
}

if (populated) {
  print(catalog.database + ' : donnees existantes conservees.');
} else {
  const collections = catalog.collections.map(collection => ({
    ...collection,
    documents: fs.readFileSync('/seed/mongodb/' + collection.file, 'utf8')
      .split(/\r?\n/).filter(line => line.trim()).map(line => EJSON.parse(line, { relaxed: false })),
  }));
  for (const collection of collections) {
    if (!target.getCollectionNames().includes(collection.name)) target.createCollection(collection.name);
    for (const index of collection.indexes) {
      if (index.name === '_id_') continue;
      const options = {};
      for (const key of ['name', 'unique', 'sparse', 'expireAfterSeconds', 'partialFilterExpression', 'collation', 'wildcardProjection', 'hidden']) {
        if (index[key] !== undefined) options[key] = index[key];
      }
      target.getCollection(collection.name).createIndex(index.key, options);
    }
  }
  const session = db.getMongo().startSession();
  try {
    session.startTransaction({ writeConcern: { w: 'majority' } });
    const snapshot = session.getDatabase(catalog.database);
    for (const collection of collections) {
      if (collection.documents.length) snapshot.getCollection(collection.name).insertMany(collection.documents);
    }
    session.commitTransaction();
    print(catalog.database + ' : copie locale importee.');
  } catch (error) {
    session.abortTransaction();
    throw error;
  } finally {
    session.endSession();
  }
}
