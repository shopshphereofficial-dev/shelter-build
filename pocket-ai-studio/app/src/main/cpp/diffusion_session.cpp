#include "diffusion_session.h"
#include <memory>
#include <utility>
#include <stdexcept>

mls::DiffusionSession::DiffusionSession(std::string resource_path, int memory_mode)
    : resource_path_(std::move(resource_path)), memory_mode_(memory_mode) {
    diffusion_.reset(Diffusion::createDiffusion(
        resource_path_, DiffusionModelType::STABLE_DIFFUSION_1_5,
        MNNForwardType::MNN_FORWARD_OPENCL, memory_mode_));
    if (!diffusion_) throw std::runtime_error("MNN could not create the OpenCL diffusion engine.");
    diffusion_->load();
    loaded_ = true;
}

void mls::DiffusionSession::Run(const std::string& prompt, const std::string& image_path,
                                int iter_num, int random_seed,
                                const std::function<void(int)>& progressCallback) {
    if (!loaded_) {
        diffusion_->load();
        loaded_ = true;
    }
    diffusion_->run(prompt, image_path, iter_num, random_seed, progressCallback);
    if (memory_mode_ != 1) loaded_ = false;
}
