cmake_minimum_required(VERSION 3.22.1)
project(mnnllmapp LANGUAGES C CXX)

set(MNN_SOURCE_ROOT "${CMAKE_CURRENT_SOURCE_DIR}/../../../../../mnn-src")
set(MNN_INSTALL_ROOT "${MNN_SOURCE_ROOT}/project/android/build_64")
set(LIB_PATH "${MNN_INSTALL_ROOT}/lib")

add_library(mnnllmapp SHARED diffusion_jni.cpp diffusion_session.cpp)
target_compile_features(mnnllmapp PRIVATE cxx_std_17)
target_link_options(mnnllmapp PRIVATE "-Wl,-z,max-page-size=16384")

include_directories(
    "${MNN_SOURCE_ROOT}/include"
    "${MNN_SOURCE_ROOT}/transformers/diffusion/engine/include"
    "${MNN_SOURCE_ROOT}/3rd_party"
    "${CMAKE_CURRENT_SOURCE_DIR}"
)

add_library(MNN SHARED IMPORTED)
set_target_properties(MNN PROPERTIES IMPORTED_LOCATION "${LIB_PATH}/libMNN.so")

target_link_libraries(mnnllmapp PRIVATE MNN android log)
