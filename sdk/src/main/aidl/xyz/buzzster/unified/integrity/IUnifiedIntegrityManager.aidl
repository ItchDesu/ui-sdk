package xyz.buzzster.unified.integrity;

interface IUnifiedIntegrityManager {
    List<String> getProviderSet(in String projectId);
    String requestIntegrityToken(in String backendId, in String projectId, in byte[] requestHash);
}
