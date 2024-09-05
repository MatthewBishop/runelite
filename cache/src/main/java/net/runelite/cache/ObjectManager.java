/*
 * Copyright (c) 2016-2017, Adam <Adam@sigterm.info>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package net.runelite.cache;

import java.io.IOException;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import net.runelite.cache.definitions.ObjectDefinition;
import net.runelite.cache.definitions.exporters.ObjectExporter;
import net.runelite.cache.definitions.loaders.ObjectLoader;
import com.displee.cache.index.archive.Archive;
import net.runelite.cache.fs.ArchiveFiles;
import com.displee.cache.index.archive.file.File;
import com.displee.cache.index.Index;
import net.runelite.cache.fs.Storage;
import com.displee.cache.CacheLibrary;
import net.runelite.cache.util.IDClass;

public class ObjectManager
{
	private final CacheLibrary store;
	private final Map<Integer, ObjectDefinition> objects = new HashMap<>();

	public ObjectManager(CacheLibrary store)
	{
		this.store = store;
	}

	public void load() throws IOException
	{
		ObjectLoader loader = new ObjectLoader();

		Storage storage = store.getStorage();
		Index index = store.index(IndexType.CONFIGS);
		Archive archive = index.archive(ConfigType.OBJECT.getId());

		loader.configureForRevision(archive.getRevision());

		byte[] archiveData = storage.loadArchive(archive);
		ArchiveFiles files = archive.getFiles(archiveData);

		for (File f : files.files())
		{
			ObjectDefinition def = loader.load(f.getId(), f.getData());
			objects.put(f.getId(), def);
		}
	}

	public Collection<ObjectDefinition> getObjects()
	{
		return Collections.unmodifiableCollection(objects.values());
	}

	public ObjectDefinition getObject(int id)
	{
		return objects.get(id);
	}

	public void dump(java.io.File out) throws IOException
	{
		out.mkdirs();

		for (ObjectDefinition def : objects.values())
		{
			ObjectExporter exporter = new ObjectExporter(def);

			java.io.File targ = new java.io.File(out, def.getId() + ".json");
			exporter.exportTo(targ);
		}
	}

	public void java(java.io.File java) throws IOException
	{
		java.mkdirs();
		try (IDClass ids = IDClass.create(java, "ObjectID");
			IDClass nulls = IDClass.create(java, "NullObjectID"))
		{
			for (ObjectDefinition def : objects.values())
			{
				if ("null".equals(def.getName()))
				{
					nulls.add(def.getName(), def.getId());
				}
				else
				{
					ids.add(def.getName(), def.getId());
				}
			}
		}
	}
}
