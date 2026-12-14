cmake_minimum_required(VERSION 3.22.1)
project(livesub_whisper)

# Place whisper.cpp source under feature/stt/src/main/cpp/whisper.cpp/
# git clone https://github.com/ggerganov/whisper.cpp.git feature/stt/src/main/cpp/whisper.cpp
if(EXISTS "${CMAKE_CURRENT_SOURCE_DIR}/whisper.cpp/CMakeLists.txt")
    set(WHISPER_BUILD_TESTS OFF CACHE BOOL "" FORCE)
    set(WHISPER_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
    add_subdirectory(whisper.cpp)
    add_definitions(-DHAVE_WHISPER_CPP=1)
endif()

add_library(livesub_whisper SHARED whisper_jni.cpp)

find_library(log-lib log)
if(TARGET whisper)
    target_link_libraries(livesub_whisper whisper ${log-lib})
else()
    target_link_libraries(livesub_whisper ${log-lib})
endif()
