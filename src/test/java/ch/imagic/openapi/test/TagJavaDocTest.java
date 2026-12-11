// Copyright 2025 Imagic Bildverarbeitung AG CH-8152 Glattbrugg
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
// http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.
//
package ch.imagic.openapi.test;

import ch.imagic.openapi.OpenApiGenerator;
import ch.imagic.openapi.OpenApiGeneratorConfig;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * This test checks that the description of an operation that has a tag ends up as javadoc in the tag interface.
 */
public class TagJavaDocTest {

    @Rule
    public TemporaryFolder temp = new TemporaryFolder();

    @Test
    public void test() throws Exception {
        File sourceDir = temp.newFolder("src");

        OpenApiGeneratorConfig config = new OpenApiGeneratorConfig();
        config.setSchema(new File("petstore-expanded.json"));
        config.setPackageName("undertest");
        config.setCommonPackageName("undertest.common");
        config.setApiSourceTargetDir(sourceDir);
        config.setImplSourceTargetDir(sourceDir);
        config.setCommonImplSourceTargetDir(sourceDir);
        config.setCommonApiSourceTargetDir(sourceDir);
        config.setGson(true);
        config.setJsr380(true);

        OpenApiGenerator.generate(config);

        File tagInterface = new File(sourceDir, "undertest/api/tags/PetApi.java");
        Assert.assertTrue(tagInterface.isFile());

        String source = new String(Files.readAllBytes(tagInterface.toPath()), StandardCharsets.UTF_8);
        Assert.assertTrue(source, source.contains(" * deletes a single pet based on the ID supplied"));
    }
}
