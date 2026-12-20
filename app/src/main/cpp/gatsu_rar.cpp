#include <jni.h>

#include <archive.h>
#include <archive_entry.h>

#include <algorithm>
#include <cerrno>
#include <cstdio>
#include <cstring>
#include <cctype>
#include <cstdint>
#include <string>
#include <vector>
#include <sys/stat.h>
#include <dirent.h>

namespace {
std::string javaString(JNIEnv* env, jstring value) {
    if (value == nullptr) return {};
    const char* utf = env->GetStringUTFChars(value, nullptr);
    std::string result(utf != nullptr ? utf : "");
    env->ReleaseStringUTFChars(value, utf);
    return result;
}

bool isImage(const std::string& name) {
    std::string lower = name;
    std::transform(lower.begin(), lower.end(), lower.begin(), [](unsigned char c) {
        return static_cast<char>(::tolower(c));
    });
    return lower.size() >= 4 &&
        (lower.rfind(".jpg") == lower.size() - 4 ||
         lower.rfind(".jpeg") == lower.size() - 5 ||
         lower.rfind(".png") == lower.size() - 4 ||
         lower.rfind(".webp") == lower.size() - 5 ||
         lower.rfind(".bmp") == lower.size() - 4 ||
         lower.rfind(".svg") == lower.size() - 4);
}

void clearDirectory(const std::string& directory) {
    DIR* dir = ::opendir(directory.c_str());
    if (dir == nullptr) return;
    dirent* item = nullptr;
    while ((item = ::readdir(dir)) != nullptr) {
        if (std::strcmp(item->d_name, ".") == 0 || std::strcmp(item->d_name, "..") == 0) continue;
        std::string path = directory + "/" + item->d_name;
        struct stat info {};
        if (::lstat(path.c_str(), &info) == 0 && S_ISREG(info.st_mode)) ::remove(path.c_str());
    }
    ::closedir(dir);
}
}

extern "C"
jint Java_com_evrx_gatsu_reader_rar_RarNative_extract(
    JNIEnv* env,
    jclass,
    jstring archivePath,
    jstring outputDirectory
) {
    const std::string archiveName = javaString(env, archivePath);
    const std::string outputName = javaString(env, outputDirectory);
    ::mkdir(outputName.c_str(), 0700);
    clearDirectory(outputName);

    archive* archiveHandle = archive_read_new();
    archive_read_support_format_rar(archiveHandle);
    archive_read_support_format_rar5(archiveHandle);

    if (archive_read_open_filename(archiveHandle, archiveName.c_str(), 1024 * 1024) != ARCHIVE_OK) {
        archive_read_free(archiveHandle);
        return -1;
    }

    archive_entry* entry = nullptr;
    jint extracted = 0;
    std::uint64_t totalBytes = 0;
    while (archive_read_next_header(archiveHandle, &entry) == ARCHIVE_OK) {
        if (extracted >= 20'000) {
            archive_read_close(archiveHandle);
            archive_read_free(archiveHandle);
            clearDirectory(outputName);
            return -2;
        }
        const char* rawName = archive_entry_pathname(entry);
        if (rawName == nullptr) continue;
        std::string name(rawName);
        if (!isImage(name)) {
            archive_read_data_skip(archiveHandle);
            continue;
        }

        const std::size_t slash = name.find_last_of("/\\");
        const std::string fileName = slash == std::string::npos ? name : name.substr(slash + 1);
        char finalName[32];
        std::snprintf(finalName, sizeof(finalName), "%06d-", extracted);
        const std::string destination = outputName + "/" + std::string(finalName) + fileName;

        FILE* output = std::fopen(destination.c_str(), "wb");
        if (output == nullptr) {
            archive_read_data_skip(archiveHandle);
            continue;
        }

        constexpr std::size_t bufferSize = 64 * 1024;
        std::vector<char> buffer(bufferSize);
        la_ssize_t read = 0;
        bool failed = false;
        bool limitExceeded = false;
        std::uint64_t entryBytes = 0;
        while ((read = archive_read_data(archiveHandle, buffer.data(), buffer.size())) > 0) {
            entryBytes += static_cast<std::uint64_t>(read);
            totalBytes += static_cast<std::uint64_t>(read);
            if (entryBytes > 128ULL * 1024 * 1024 || totalBytes > 1024ULL * 1024 * 1024) {
                limitExceeded = true;
                break;
            }
            if (std::fwrite(buffer.data(), 1, static_cast<std::size_t>(read), output) !=
                static_cast<std::size_t>(read)) {
                failed = true;
                break;
            }
        }
        std::fclose(output);
        if (limitExceeded) {
            std::remove(destination.c_str());
            archive_read_close(archiveHandle);
            archive_read_free(archiveHandle);
            clearDirectory(outputName);
            return -2;
        }
        if (read < 0 || failed) {
            std::remove(destination.c_str());
            continue;
        }
        ++extracted;
    }

    archive_read_close(archiveHandle);
    archive_read_free(archiveHandle);
    return extracted;
}
