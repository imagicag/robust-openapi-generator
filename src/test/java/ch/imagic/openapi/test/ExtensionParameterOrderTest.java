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
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * This test checks that an operation of an extension schema that only differs from the base schema in the order of its parameters
 * reuses the request class of the base schema.
 */
public class ExtensionParameterOrderTest {

    @Rule
    public TemporaryFolder temp = new TemporaryFolder();

    @Test
    public void test() throws Exception {
        File baseSchema = new File("petstore-expanded.json");
        JsonObject schema = new Gson().fromJson(new String(Files.readAllBytes(baseSchema.toPath()), StandardCharsets.UTF_8), JsonObject.class);
        JsonObject paths = schema.getAsJsonObject("paths");

        //Same parameters as the base schema, but in reverse order.
        JsonObject findPets = paths.getAsJsonObject("/pets").getAsJsonObject("get");
        JsonArray parameters = findPets.getAsJsonArray("parameters");
        Assert.assertEquals(2, parameters.size());
        JsonArray reversed = new JsonArray();
        for (JsonElement parameter : parameters) {
            JsonArray next = new JsonArray();
            next.add(parameter);
            next.addAll(reversed);
            reversed = next;
        }
        Assert.assertNotEquals(parameters, reversed);
        findPets.add("parameters", reversed);

        //An additional parameter that the base schema does not have.
        JsonObject extra = new JsonObject();
        extra.addProperty("name", "extra");
        extra.addProperty("in", "query");
        JsonObject extraSchema = new JsonObject();
        extraSchema.addProperty("type", "string");
        extra.add("schema", extraSchema);
        paths.getAsJsonObject("/pets/{id}").getAsJsonObject("delete").getAsJsonArray("parameters").add(extra);

        File extensionSchema = temp.newFile("extension.json");
        Files.write(extensionSchema.toPath(), new Gson().toJson(schema).getBytes(StandardCharsets.UTF_8));

        File sourceDir = temp.newFolder("src");
        File extensionDir = temp.newFolder("ext");

        OpenApiGeneratorConfig config = new OpenApiGeneratorConfig();
        config.setSchema(baseSchema);
        config.setPackageName("undertest");
        config.setCommonPackageName("undertest.common");
        config.setApiSourceTargetDir(sourceDir);
        config.setImplSourceTargetDir(sourceDir);
        config.setCommonImplSourceTargetDir(sourceDir);
        config.setCommonApiSourceTargetDir(sourceDir);
        config.setGson(true);
        config.setJsr380(true);

        config.setExtensionSchema(extensionSchema);
        config.setExtensionPackage("undertest.old");
        config.setExtensionApiSource(extensionDir);
        config.setExtensionImplSource(extensionDir);
        config.setExtensionTagSuffix("ApiOld");
        config.setExtensionModelSuffix("Old");
        config.setExtensionRequestSuffix("RequestOld");
        config.setExtensionResponseSuffix("ResponseOld");
        config.setExtensionOperationSuffix("Old");

        OpenApiGenerator.generate(config);

        Assert.assertTrue(new File(sourceDir, "undertest/api/request/FindPetsRequest.java").isFile());
        Assert.assertTrue(new File(sourceDir, "undertest/api/request/DeletePetRequest.java").isFile());

        //The changed operation needs its own request class, the reordered operation does not.
        Assert.assertTrue(new File(extensionDir, "undertest/old/api/request/DeletePetRequestOld.java").isFile());
        Assert.assertFalse(new File(extensionDir, "undertest/old/api/request/FindPetsRequestOld.java").exists());
    }
}
