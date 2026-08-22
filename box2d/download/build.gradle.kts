import org.gradle.api.file.RelativePath
import java.io.File
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption

plugins {
    id("java")
}

val box2dVersion = libs.versions.box2dSource.get()

val box2dSourceRoot = layout.buildDirectory.dir("box2d-source").get().asFile
val box2dArchiveFile = layout.buildDirectory.file("tmp/box2d-source.zip").get().asFile
val box2dOriginalSampleBuildDir = layout.buildDirectory.dir("box2d-original-sample").get().asFile
val box2dOriginalSampleImGuiHeader = box2dSourceRoot.resolve("build/imgui/imconfig.h")
val box2dOriginalSampleBuildType = providers.gradleProperty("box2dSampleBuildType").orElse("Release")
val box2dCmakeExecutable = providers.gradleProperty("box2dCmakeExecutable").orElse("cmake")

fun originalSampleExecutable(buildType: String): File {
    val executableName = if(System.getProperty("os.name").lowercase().contains("win")) {
        "samples.exe"
    }
    else {
        "samples"
    }
    val candidates = listOf(
        box2dOriginalSampleBuildDir.resolve("bin/$buildType/$executableName"),
        box2dOriginalSampleBuildDir.resolve("bin/$executableName")
    )
    return candidates.firstOrNull { it.isFile }
        ?: throw GradleException(
            "The original Box2D sample executable was not found. Checked: " +
                    candidates.joinToString { it.absolutePath }
        )
}

tasks.register("box2d_download_source") {
    group = "box2d"
    description = "Download Box2D ${box2dVersion} source into the build directory."
    inputs.property("box2dVersion", box2dVersion)
    // CMake intentionally places fetched sample dependencies under source/build. Tracking the
    // entire directory would make that normal CMake output invalidate and redownload the source.
    outputs.files(
        box2dSourceRoot.resolve("CMakeLists.txt"),
        box2dSourceRoot.resolve("samples/CMakeLists.txt"),
        box2dSourceRoot.resolve("include/box2d/box2d.h")
    )

    doLast {
        val url = "https://github.com/erincatto/box2d/archive/refs/tags/v${box2dVersion}.zip"
        println("Downloading $url")
        delete(box2dSourceRoot)
        box2dArchiveFile.parentFile.mkdirs()
        URI.create(url).toURL().openStream().use { input ->
            Files.copy(input, box2dArchiveFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
        copy {
            from(zipTree(box2dArchiveFile)) {
                eachFile {
                    val strippedSegments = relativePath.segments.drop(1)
                    if(strippedSegments.isEmpty()) {
                        exclude()
                    }
                    else {
                        relativePath = RelativePath(!isDirectory, *strippedSegments.toTypedArray())
                    }
                }
                includeEmptyDirs = false
            }
            into(box2dSourceRoot)
        }
        delete(box2dArchiveFile)
    }
}

val configureOriginalBox2DSample = tasks.register<Exec>("box2d_c_sample_configure") {
    group = "box2d"
    description = "Configure the original Box2D native sample application for $box2dVersion."
    dependsOn("box2d_download_source")

    inputs.property("box2dVersion", box2dVersion)
    inputs.property("box2dSampleBuildType", box2dOriginalSampleBuildType)
    inputs.property("box2dCmakeExecutable", box2dCmakeExecutable)
    inputs.file(box2dSourceRoot.resolve("CMakeLists.txt"))
    inputs.file(box2dSourceRoot.resolve("samples/CMakeLists.txt"))
    outputs.files(box2dOriginalSampleBuildDir.resolve("CMakeCache.txt"), box2dOriginalSampleImGuiHeader)

    doFirst {
        if(!box2dOriginalSampleImGuiHeader.isFile) {
            // A source refresh removes source/build/imgui. Clear FetchContent's stale completion
            // stamp so the next configure repopulates the dependency instead of accepting it.
            delete(
                box2dOriginalSampleBuildDir.resolve("samples/imgui-subbuild"),
                box2dOriginalSampleBuildDir.resolve("samples/imgui-build")
            )
        }
        box2dOriginalSampleBuildDir.mkdirs()
        commandLine(
            box2dCmakeExecutable.get(),
            "-S", box2dSourceRoot.absolutePath,
            "-B", box2dOriginalSampleBuildDir.absolutePath,
            "-DBOX2D_SAMPLES=ON",
            "-DBOX2D_UNIT_TESTS=OFF",
            "-DBOX2D_BENCHMARKS=OFF",
            "-DBOX2D_DOCS=OFF",
            "-DBOX2D_PROFILE=OFF",
            "-DCMAKE_BUILD_TYPE=${box2dOriginalSampleBuildType.get()}"
        )
    }
}

val buildOriginalBox2DSample = tasks.register<Exec>("box2d_c_sample_build") {
    group = "box2d"
    description = "Build the original Box2D native sample application for $box2dVersion."
    dependsOn(configureOriginalBox2DSample)

    inputs.property("box2dSampleBuildType", box2dOriginalSampleBuildType)
    inputs.property("box2dCmakeExecutable", box2dCmakeExecutable)

    doFirst {
        commandLine(
            box2dCmakeExecutable.get(),
            "--build", box2dOriginalSampleBuildDir.absolutePath,
            "--target", "samples",
            "--config", box2dOriginalSampleBuildType.get(),
            "--parallel"
        )
    }
    doLast {
        logger.lifecycle("Original Box2D sample: ${originalSampleExecutable(box2dOriginalSampleBuildType.get())}")
    }
}

tasks.register<Exec>("box2d_c_sample_run") {
    group = "box2d"
    description = "Build and run the original Box2D native sample application for $box2dVersion."
    dependsOn(buildOriginalBox2DSample)

    doFirst {
        workingDir(box2dSourceRoot)
        commandLine(originalSampleExecutable(box2dOriginalSampleBuildType.get()).absolutePath)
    }
}
