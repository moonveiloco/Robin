package com.contextos.app.data.db

import androidx.room.TypeConverter
import com.contextos.app.model.FiledBy
import com.contextos.app.model.InferenceState
import com.contextos.app.model.OriginDevice
import com.contextos.app.model.SyncState
import com.contextos.app.model.VersionVector

/**
 * Room type converters: enums are stored as their exact TEXT values from
 * SPECS.md (§5.0.1, §5.1), the vector clock as the §5.0.4 JSON literal.
 */
class Converters {
    private val json = VersionVector.defaultJson

    @TypeConverter
    fun inferenceStateToString(value: InferenceState): String = value.name

    @TypeConverter
    fun stringToInferenceState(value: String): InferenceState = InferenceState.valueOf(value)

    @TypeConverter
    fun syncStateToString(value: SyncState): String = value.name

    @TypeConverter
    fun stringToSyncState(value: String): SyncState = SyncState.valueOf(value)

    @TypeConverter
    fun filedByToString(value: FiledBy): String = value.name

    @TypeConverter
    fun stringToFiledBy(value: String): FiledBy = FiledBy.valueOf(value)

    @TypeConverter
    fun originDeviceToString(value: OriginDevice): String = value.name

    @TypeConverter
    fun stringToOriginDevice(value: String): OriginDevice = OriginDevice.valueOf(value)

    @TypeConverter
    fun versionVectorToString(value: VersionVector): String = json.encodeToString(VersionVector.serializer(), value)

    @TypeConverter
    fun stringToVersionVector(value: String): VersionVector = json.decodeFromString(VersionVector.serializer(), value)
}
