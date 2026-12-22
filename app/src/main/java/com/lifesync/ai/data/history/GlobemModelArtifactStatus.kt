package com.lifesync.ai.data.history

import android.content.Context

/** Explicit deployment guard. Evaluation JSON does not contain model parameters. */
object GlobemModelArtifactStatus {
    data class Status(val ready: Boolean, val explanation: String)

    fun inspect(context: Context): Status {
        val assets = context.applicationContext.assets.list("")?.toSet().orEmpty()
        val model = "globem_model.onnx" in assets
        val metadata = "globem_model_manifest.json" in assets
        return when {
            !model && !metadata -> Status(false,
                "No trained GLOBEM weights or preprocessing manifest in app assets. " +
                "The evaluation results JSON is not an executable model.")
            !model -> Status(false, "Preprocessing manifest exists but model weights are missing.")
            !metadata -> Status(false, "Model file exists but training preprocessing manifest is missing.")
            else -> Status(false,
                "Both files are present, but inference is deliberately disabled until " +
                "the model format, feature order, units and preprocessing have been verified.")
        }
    }
}
