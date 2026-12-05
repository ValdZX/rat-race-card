package ua.vald_zx.game.rat.race.server

import kotlinx.serialization.descriptors.elementNames
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.serializer
import ua.vald_zx.game.rat.race.card.shared.GeneratedAnchor
import ua.vald_zx.game.rat.race.card.shared.generatedLocales
import ua.vald_zx.game.rat.race.server.generation.anchorResponseFormat
import ua.vald_zx.game.rat.race.server.generation.textBatchResponseFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BalanceResponseSchemaTest {

    private val JsonObject.schema: JsonObject get() = getValue("json_schema").jsonObject.getValue("schema").jsonObject
    private val JsonObject.properties: JsonObject get() = getValue("properties").jsonObject
    private val JsonObject.required: List<String>
        get() = getValue("required").jsonArray.map { it.jsonPrimitive.content }

    @Test
    fun theSchemaAsksOnlyForTheAnchor() {
        val expected = serializer<GeneratedAnchor>().descriptor.elementNames.toList()

        val schema = anchorResponseFormat.schema

        assertEquals(expected, schema.properties.keys.toList())
        assertEquals(expected, schema.required)
        assertEquals(listOf("salaries", "currency", "shares", "dials", "worldBible", "style"), expected)
        assertEquals("json_schema", anchorResponseFormat.getValue("type").jsonPrimitive.content)
        assertTrue(
            anchorResponseFormat.getValue("json_schema").jsonObject
                .getValue("strict").jsonPrimitive.content.toBoolean(),
        )
    }

    @Test
    fun salariesAreAskedForAsWholeAmounts() {
        val properties = anchorResponseFormat.schema.properties

        val salaries = properties.getValue("salaries").jsonObject
        assertEquals("array", salaries.getValue("type").jsonPrimitive.content)
        assertEquals("integer", salaries.getValue("items").jsonObject.getValue("type").jsonPrimitive.content)
        assertEquals("string", properties.getValue("currency").jsonObject.getValue("type").jsonPrimitive.content)
    }

    @Test
    fun everyDialIsAClosedIntegerField() {
        val dials = anchorResponseFormat.schema.properties.getValue("dials").jsonObject

        assertEquals(
            listOf("inequality", "creditAvailability", "corruption", "volatility", "costOfLiving"),
            dials.properties.keys.toList(),
        )
        dials.properties.values.forEach { field ->
            assertEquals("integer", field.jsonObject.getValue("type").jsonPrimitive.content)
        }
        assertEquals(false, dials.getValue("additionalProperties").jsonPrimitive.content.toBoolean())
    }

    @Test
    fun localeKeyedShareNamesBecomeAClosedObject() {
        val shareNames = anchorResponseFormat.schema.properties
            .getValue("shares").jsonObject
            .getValue("items").jsonObject.properties
            .getValue("names").jsonObject

        assertEquals(generatedLocales, shareNames.properties.keys.toList())
        assertEquals(false, shareNames.getValue("additionalProperties").jsonPrimitive.content.toBoolean())
    }

    @Test
    fun textBatchSchemaWrapsLocalizedItemsInStrictObject() {
        val schema = textBatchResponseFormat.schema
        val items = schema.properties.getValue("items").jsonObject
        val itemSchema = items.getValue("items").jsonObject

        assertEquals(listOf("items"), schema.required)
        assertEquals("array", items.getValue("type").jsonPrimitive.content)
        assertEquals(listOf("id") + generatedLocales, itemSchema.required)
        assertEquals("integer", itemSchema.properties.getValue("id").jsonObject.getValue("type").jsonPrimitive.content)
        generatedLocales.forEach { locale ->
            val localized = itemSchema.properties.getValue(locale).jsonObject
            assertEquals(listOf("name", "description"), localized.required)
            assertEquals(false, localized.getValue("additionalProperties").jsonPrimitive.content.toBoolean())
        }
    }
}
