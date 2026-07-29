package org.opentmf.errors.spring;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * The TMF-style {@code Error} body, field-compatible with the established dnext wire shape. Both
 * {@code code} and {@code status} carry the registry wire value; per-item details of aggregate
 * codes ride in {@link #getErrorDetail() errorDetail}.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TmfError {

  private String code;
  private String reason;
  private String message;
  private String status;
  private String referenceError;
  private List<TmfError> errorDetail;

  @JsonProperty("@baseType")
  private String baseType;

  @JsonProperty("@schemaLocation")
  private String schemaLocation;

  @JsonProperty("@type")
  private String type;

  public String getCode() {
    return code;
  }

  public void setCode(String code) {
    this.code = code;
  }

  public String getReason() {
    return reason;
  }

  public void setReason(String reason) {
    this.reason = reason;
  }

  public String getMessage() {
    return message;
  }

  public void setMessage(String message) {
    this.message = message;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public String getReferenceError() {
    return referenceError;
  }

  public void setReferenceError(String referenceError) {
    this.referenceError = referenceError;
  }

  public List<TmfError> getErrorDetail() {
    return errorDetail;
  }

  public void setErrorDetail(List<TmfError> errorDetail) {
    this.errorDetail = errorDetail;
  }

  public String getBaseType() {
    return baseType;
  }

  public void setBaseType(String baseType) {
    this.baseType = baseType;
  }

  public String getSchemaLocation() {
    return schemaLocation;
  }

  public void setSchemaLocation(String schemaLocation) {
    this.schemaLocation = schemaLocation;
  }

  public String getType() {
    return type;
  }

  public void setType(String type) {
    this.type = type;
  }
}
