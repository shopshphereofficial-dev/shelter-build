#include "diffusion_session.h"
#include <memory>
#include <utility>
#include <stdexcept>
#include <filesystem>

mls::DiffusionSession::DiffusionSession(std::string resource_path, int memory_mode)
    : resource_path_(std::move(resource_path)), memory_mode_(memory_mode) {
    const char* required[] = {
        "text_encoder.mnn", "text_encoder.mnn.weight",
        "unet.mnn", "unet.mnn.weight",
        "vae_decoder.mnn", "vae_decoder.mnn.weight",
        "tokenizer.mtok"
    };
    for (const auto* name : required) {
        const auto file = std::filesystem::path(resource_path_) / name;
        if (!std::filesystem::exists(file) || std::filesystem::file_size(file) == 0) {
            throw std::runtime_error(std::string("Missing or empty model file: ") + file.string());
        }
    }

    diffusion_.reset(Diffusion::createDiffusion(
        resource_path_, DiffusionModelType::STABLE_DIFFUSION_1_5,
        MNNForwardType::MNN_FORWARD_OPENCL, memory_mode_));
    if (!diffusion_) throw std::runtime_error("MNN could not create the OpenCL diffusion engine.");

    if (!diffusion_->load()) {
        throw std::runtime_error("MNN failed to load Stable Diffusion. Check model files and device memory.");
    }
    loaded_ = true;
}

void mls::DiffusionSession::Run(const std::string& prompt, const std::string& image_path,
                                int iter_num, int random_seed,
                                const std::function<void(int)>& progressCallback) {
    if (!loaded_) {
        if (!diffusion_->load()) {
            throw std::runtime_error("MNN failed to reload the diffusion model.");
        }
        loaded_ = true;
    }
    const bool success = diffusion_->run(prompt, image_path, iter_num, random_seed, progressCallback);
    if (!success) {
        throw std::runtime_error("MNN image generation returned failure. Check model files and OpenCL support.");
    }
    if (!std::filesystem::exists(image_path) || std::filesystem::file_size(image_path) == 0) {
        throw std::runtime_error("MNN finished without creating an output image.");
    }
    if (memory_mode_ != 1) loaded_ = false;
}
