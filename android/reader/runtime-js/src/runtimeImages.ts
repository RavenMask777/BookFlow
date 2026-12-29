import {
  computeWhiteDimCurve,
  processInlineImagesInContainer,
  resolveEffectiveImageMode,
  type ImageRenderMode,
  type ImageTransformOptions,
} from './imageTransform';

export interface BfImagesApi {
  computeWhiteDimCurve: (dimPercent: number) => number[];
  resolveEffectiveImageMode: (options: ImageTransformOptions) => ImageRenderMode;
  processInlineImagesInContainer: (
    container: HTMLElement,
    options: ImageTransformOptions,
    onImageMutated?: () => void
  ) => void;
}

(window as unknown as { __bfImages?: BfImagesApi }).__bfImages = {
  computeWhiteDimCurve,
  resolveEffectiveImageMode,
  processInlineImagesInContainer,
};
