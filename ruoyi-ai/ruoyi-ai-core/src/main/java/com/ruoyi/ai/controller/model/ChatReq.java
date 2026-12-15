package com.ruoyi.ai.controller.model;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.util.List;

public class ChatReq {

  private Long agentFlowId;

  private Long agentId;

  @NotBlank
  private String prompt;

  @NotBlank
  private String clientId;

  @NotBlank
  private String sessionId;

  private List<Long> attachmentIds;

  private boolean webSearch;

  /**
   * 业务对象类型（device / borrow / repair / consumable），用于把 AI 会话绑定到具体业务对象
   */
  @Size(max = 30, message = "业务类型长度不能超过30个字符")
  private String bizType;

  /**
   * 业务对象ID
   */
  @Size(max = 64, message = "业务对象ID长度不能超过64个字符")
  private String bizId;

  /**
   * 业务对象标识（设备编号、维修单号等，便于模型感知当前对象）
   */
  @Size(max = 255, message = "业务对象标识长度不能超过255个字符")
  private String bizLabel;

  public Long getAgentId() {
    return agentId;
  }

  public void setAgentId(Long agentId) {
    this.agentId = agentId;
  }

  public String getPrompt() {
    return prompt;
  }

  public void setPrompt(String prompt) {
    this.prompt = prompt;
  }

  public String getSessionId() {
    return sessionId;
  }

  public void setSessionId(String sessionId) {
    this.sessionId = sessionId;
  }

  public String getClientId() {
    return clientId;
  }

  public void setClientId(String clientId) {
    this.clientId = clientId;
  }

  public Long getAgentFlowId() {
    return agentFlowId;
  }

  public void setAgentFlowId(Long agentFlowId) {
    this.agentFlowId = agentFlowId;
  }

  public List<Long> getAttachmentIds() {
    return attachmentIds;
  }

  public void setAttachmentIds(List<Long> attachmentIds) {
    this.attachmentIds = attachmentIds;
  }

  public boolean isWebSearch() {
    return webSearch;
  }

  public void setWebSearch(boolean webSearch) {
    this.webSearch = webSearch;
  }

  public String getBizType() {
    return bizType;
  }

  public void setBizType(String bizType) {
    this.bizType = bizType;
  }

  public String getBizId() {
    return bizId;
  }

  public void setBizId(String bizId) {
    this.bizId = bizId;
  }

  public String getBizLabel() {
    return bizLabel;
  }

  public void setBizLabel(String bizLabel) {
    this.bizLabel = bizLabel;
  }

  @Override
  public String toString() {
    return "ChatReq{" +
        "agentFlowId=" + agentFlowId +
        "agentId=" + agentId +
        ", prompt='" + prompt + '\'' +
        ", clientId='" + clientId + '\'' +
        ", sessionId='" + sessionId + '\'' +
        ", attachmentIds='" + attachmentIds + '\'' +
        ", webSearch='" + webSearch + '\'' +
        ", bizType='" + bizType + '\'' +
        ", bizId='" + bizId + '\'' +
        ", bizLabel='" + bizLabel + '\'' +
        '}';
  }
}
