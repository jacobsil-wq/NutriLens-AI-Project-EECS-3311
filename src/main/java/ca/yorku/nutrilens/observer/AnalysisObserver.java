package ca.yorku.nutrilens.observer;

@FunctionalInterface
public interface AnalysisObserver {
    void onProgress(String message);
}
