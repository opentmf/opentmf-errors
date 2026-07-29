package org.opentmf.errors;

import java.util.Arrays;
import java.util.List;

/**
 * The shared error-code seed catalog: 59 entries extracted 2026-07-28 from the established dnext
 * catalog, wire-value-identical so responses stay interoperable with everything already speaking
 * those codes. This enum is the source of truth; {@code error-codes.json} in this jar is generated
 * from it and kept in sync by a unit test.
 *
 * <p>Entries are keyed by SEMANTIC NAME, not by code: {@code 400.422-98}
 * ({@link #AGGREGATE_API_VALIDATION} + {@link #API_VALIDATION}) and {@code 400.422-99}
 * ({@link #AGGREGATE_BUSINESS_VALIDATION} + {@link #BUSINESS_VALIDATION}) deliberately share a
 * code — one meaning in aggregate/single form, per-rule details riding in {@code errorDetail[]}.
 *
 * <p>{@link #DRY_RUN_SUCCESS} ({@code 200.200-99}) is a SUCCESS code living in the error catalog:
 * it renders as a body with HTTP 200. Consumers must not treat presence-of-code as failure.
 *
 * <p>{@link #API_VALIDATION_EXECUTION_FAILED} and {@link #BUSINESS_VALIDATION_EXECUTION_FAILED}
 * ({@code 500.522-98/-99}) return HTTP 400 while their code says 500 — mirrored faithfully from
 * the source catalog; flagged for an explicit keep-or-fix decision (append-only rule: a fix mints
 * a new variant).
 *
 * <p>The catalog is append-only: a published code never changes meaning or HTTP status.
 */
public enum CommonErrorCode implements ErrorCode {

  /** Dry-run success ({@code DryRunSuccessException}) — a success code, not a failure. */
  DRY_RUN_SUCCESS(
      "200.200-99",
      200,
      "Processable Payload - Business Rule Validations successfully executed.",
      "Request can be submitted without x-dry-run header to perform actual operation."),

  /** Missing/invalid authentication ({@code UnauthorizedException}). */
  UNAUTHORIZED(
      "400.401",
      401,
      "Missing/invalid authentication or missing http-Request Header field: \"Authorization\"",
      "Repeat the request with a new or replaced http-Request Header field: \"Authorization\""),

  /** Insufficient authorization ({@code ForbiddenException}). */
  FORBIDDEN(
      "400.403",
      403,
      "Invalid/Insufficient authorization and credentials to perform the requested operation on"
          + " the given resource",
      "Repeat the request with new or replaced credentials/roles"),

  /** Resource not found ({@code NotFoundException}). */
  NOT_FOUND(
      "400.404",
      404,
      "The server has not found anything matching the Request-URI",
      "Repeat the request with new or updated Request-URI"),

  /** Referenced entity does not exist ({@code ReferenceNotFoundException}). */
  REFERENCE_NOT_FOUND(
      "400.404-1",
      400,
      "Referenced value of: {fieldName} with id {value} must be created first",
      CommonErrorCode.RESUBMIT_WITH_VALID_PAYLOAD),

  /** HTTP method not allowed ({@code MethodNotAllowedException}). */
  METHOD_NOT_ALLOWED(
      "400.405",
      405,
      "The http-method {method} is not allowed for the {resource} in the Request-URI",
      "Repeat the request with supported http-method as per API specification"),

  /** Operation condition failed ({@code NotAcceptableException}). */
  NOT_ACCEPTABLE(
      "400.406",
      406,
      "Not Acceptable. Operation condition failed.",
      "Operation condition failed."),

  /** Missing/unsupported Accept header ({@code NotAcceptableAcceptHeaderException}). */
  NOT_ACCEPTABLE_ACCEPT_HEADER(
      "400.406-1",
      400,
      "Not Acceptable. Missing/unsupported value in http-Request Header field: \"Accept\"",
      "Resubmit the request with supported Media Type in http-Request Header field: \"Accept\","
          + " such as \"application/json\""),

  /** Missing/unsupported Content-Type header ({@code NotAcceptableContentTypeHeaderException}). */
  NOT_ACCEPTABLE_CONTENT_TYPE_HEADER(
      "400.406-2",
      400,
      "Missing/unsupported value in http-Request Header field: \"Content-Type\" for POST, PUT"
          + " and/or PATCH",
      "Resubmit the request with supported Media Type in http-Request Header field:"
          + " \"Content-Type\""),

  /** Missing/unsupported request header ({@code NotAcceptableHeaderException}). */
  NOT_ACCEPTABLE_HEADER(
      "400.406-3",
      400,
      "Not Acceptable. Missing/unsupported value in http-Request Header field: {headerName}",
      "Resubmit the request with supported header value. Current Value: {currentValue}"),

  /** Conflicting validation headers ({@code ConflictingValidationHeadersException}). */
  CONFLICTING_VALIDATION_HEADERS(
      "400.406-4",
      400,
      "Not Acceptable. Conflicting validation headers.",
      "Both X-Business-Validation-Off and X-Dry-Run headers cannot be set true at the same time."),

  /** State conflict ({@code ConflictException}). */
  CONFLICT(
      "400.409",
      409,
      "The request could not be completed due to a conflict with the current state of the"
          + " resource.",
      "Resubmit the request, after resolving the conflict or waiting for lock to be removed."),

  /** Invalid If-Match header ({@code InvalidIfMatchHeaderException}). */
  INVALID_IF_MATCH_HEADER(
      "400.412",
      412,
      "The revision number of this {name} is invalid! Check your If-Match header",
      "Resubmit the request with valid/supported If-Match header."),

  /** Payload too large ({@code PayloadTooLargeException}). */
  PAYLOAD_TOO_LARGE(
      "400.413",
      400,
      "Unprocessable or Unsupported Payload - Payload Too Large in Request Body",
      "Request Payload Too Long/Large and cannot be parsed/processed. Resubmit the request with"
          + " syntactically correct and supported payload format."),

  /** Request URI too long ({@code URITooLongException}). */
  URI_TOO_LONG(
      "400.414",
      400,
      "Unprocessable or Unsupported Request URI. URI too long",
      "URI too long. Resubmit the request with valid/supported Request URI"),

  /** Syntactically broken payload ({@code UnprocessablePayloadException}). */
  UNPROCESSABLE_PAYLOAD(
      "400.415",
      400,
      "Unprocessable or Unsupported Payload - Syntax/Structural Error in Request Body",
      "The request body contains mal-formed (i.e., syntactically incorrect), erroneous context."
          + " In case of DELETE, GET operations Request Payload must NOT be provided. Resubmit"
          + " the request with syntactically correct and supported payload format."),

  /** Duplicate entity id ({@code DuplicateIdException}). */
  DUPLICATE_ID(
      "400.422-1",
      400,
      "Unprocessable Payload - Duplicate Key. Cannot create object. Entity with ID already"
          + " exists.",
      CommonErrorCode.RESUBMIT_WITH_VALID_PAYLOAD),

  /** Unprocessable request URI or path parameters ({@code UnprocessableRequestURIException}). */
  UNPROCESSABLE_REQUEST_URI(
      "400.422-10",
      400,
      "Unprocessable or Unsupported Request URI and/or Path Parameters",
      "The URL Path Parameter context contains mal-formed (i.e., syntactically incorrect),"
          + " erroneous context. Resubmit the request with valid/supported Request URI"),

  /** Unsupported URL path parameter ({@code InvalidPathParameterException}). */
  INVALID_PATH_PARAMETER(
      "400.422-11",
      400,
      "Request URI Path Parameter Problem in http-GET. Unsupported URL Path Parameter:"
          + " {urlParameter}",
      CommonErrorCode.RESUBMIT_WITH_VALID_REQUEST_URI),

  /** Invalid sort parameter value ({@code InvalidSortParameterException}). */
  INVALID_SORT_PARAMETER(
      "400.422-12",
      400,
      "Request URI Path Parameter Value Problem in http-GET. Invalid/unsupported URL Path"
          + " Parameter value for sort.",
      CommonErrorCode.RESUBMIT_WITH_VALID_REQUEST_URI),

  /** Invalid filter parameter value ({@code InvalidPathParameterValueException}). */
  INVALID_PATH_PARAMETER_VALUE(
      "400.422-13",
      400,
      "Request URI Path Parameter Value Problem in http-GET. Invalid/mal-formed URL Path"
          + " Parameter for filter.",
      CommonErrorCode.RESUBMIT_WITH_VALID_REQUEST_URI),

  /** Invalid fields parameter value ({@code InvalidFieldParameterException}). */
  INVALID_FIELD_PARAMETER(
      "400.422-14",
      400,
      "Request URI Path Parameter Value Problem in http-GET. Invalid/mal-formed URL Path"
          + " Parameter for fields.",
      CommonErrorCode.RESUBMIT_WITH_VALID_REQUEST_URI),

  /** Additional (unknown) fields in payload ({@code AdditionalFieldException}). */
  ADDITIONAL_FIELD(
      "400.422-15",
      400,
      "Unprocessable Payload - Validation Error in Request Body. Additional Fields: {attributes}",
      CommonErrorCode.RESUBMIT_WITH_VALID_PAYLOAD),

  /** Invalid object type in payload ({@code InvalidObjectTypeException}). */
  INVALID_OBJECT_TYPE(
      "400.422-16",
      400,
      "Unprocessable Payload - Validation Error in Request Body.",
      CommonErrorCode.RESUBMIT_WITH_VALID_PAYLOAD),

  /** Inconsistent data in payload ({@code InconsistentDataException}). */
  INCONSISTENT_DATA(
      "400.422-17",
      400,
      "Unprocessable Payload - Validation Error in Request Body. Invalid value: {value} for"
          + " {attribute}. Inconsistent data",
      "Resubmit the request with valid/supported Request URI."),

  /** Invalid boolean value ({@code InvalidBooleanException}). */
  INVALID_BOOLEAN(
      "400.422-18",
      400,
      "Unprocessable Payload - Validation Error in Request Body. Invalid value: {value} for"
          + " {attribute}. Invalid Boolean",
      CommonErrorCode.RESUBMIT_WITH_VALID_PAYLOAD),

  /** Duplicate entity id and version ({@code DuplicateIdAndVersionException}). */
  DUPLICATE_ID_AND_VERSION(
      "400.422-19",
      400,
      "Unprocessable Payload - Duplicate Key. Cannot create object. Entity with ID and Version"
          + " already exists.",
      CommonErrorCode.RESUBMIT_WITH_VALID_PAYLOAD),

  /** Missing mandatory fields ({@code MissingRequiredFieldException}). */
  MISSING_REQUIRED_FIELD(
      "400.422-2",
      400,
      "Unprocessable Payload - Validation Error in Request Body. Missing Mandatory Fields:"
          + " {attributes}",
      CommonErrorCode.RESUBMIT_WITH_VALID_PAYLOAD),

  /** Blank mandatory fields ({@code BlankMandatoryFieldException}). */
  BLANK_MANDATORY_FIELD(
      "400.422-20",
      400,
      "Unprocessable Payload - Validation Error in Request Body. Blank Mandatory Fields:"
          + " {attributes}",
      CommonErrorCode.RESUBMIT_WITH_VALID_PAYLOAD),

  /** Invalid token claim ({@code InvalidTokenClaimException}). */
  INVALID_TOKEN_CLAIM(
      "400.422-21",
      400,
      "Invalid Token - Claim Error in Token Value. Invalid/unsupported Token value.",
      "Resubmit the token with valid/supported token value."),

  /** Field must be null or non-blank ({@code NullableOrNotBlankMandatoryFieldException}). */
  NULLABLE_OR_NOT_BLANK_MANDATORY_FIELD(
      "400.422-22",
      400,
      "Unprocessable Payload - Validation Error in Request Body. Mandatory Fields must be either"
          + " null or non-blank: {attributes}",
      CommonErrorCode.RESUBMIT_WITH_VALID_PAYLOAD),

  /** Missing URL path parameter ({@code InvalidUrlParameterException}). */
  INVALID_URL_PARAMETER(
      "400.422-23",
      400,
      "Request URI Path Parameter Problem in http-GET. Missing URL Path Parameter:"
          + " {urlParameter}",
      CommonErrorCode.RESUBMIT_WITH_VALID_REQUEST_URI),

  /** Unsupported filtering on 'extensions' ({@code UnsupportedExtensionsFilterException}). */
  UNSUPPORTED_EXTENSIONS_FILTER(
      "400.422-24",
      400,
      "Invalid filtering attempt on 'extensions' field.",
      "Filtering on the 'extensions' field is only supported via JSONPath expressions."),

  /** Numeric value out of range ({@code InvalidNumericValueRangeException}). */
  INVALID_NUMERIC_VALUE_RANGE(
      "400.422-3",
      400,
      "Unprocessable Payload - Validation Error in Request Body. Invalid value: {value} for"
          + " {attribute}. MinValue: {minValue}, MaxValue: {maxValue}",
      CommonErrorCode.RESUBMIT_WITH_VALID_PAYLOAD),

  /** String length out of range ({@code InvalidLengthException}). */
  INVALID_LENGTH(
      "400.422-4",
      400,
      "Unprocessable Payload - Validation Error in Request Body. Invalid value: {value} for"
          + " {attribute}. MinLength: {minValue}, MaxLength: {maxValue}",
      CommonErrorCode.RESUBMIT_WITH_VALID_PAYLOAD),

  /** Regex mismatch ({@code InvalidRegexException}). */
  INVALID_REGEX(
      "400.422-5",
      400,
      "Unprocessable Payload - Validation Error in Request Body. Invalid value: {value} for"
          + " {attribute}. Must comply to regexp: {regExp}",
      CommonErrorCode.RESUBMIT_WITH_VALID_PAYLOAD),

  /** Invalid date value ({@code InvalidDateException}). */
  INVALID_DATE(
      "400.422-6",
      400,
      "Unprocessable Payload - Validation Error in Request Body. Invalid value: {value} for"
          + " {attribute}. Invalid Date",
      CommonErrorCode.RESUBMIT_WITH_VALID_PAYLOAD),

  /** Invalid numeric value ({@code InvalidNumberException}). */
  INVALID_NUMBER(
      "400.422-7",
      400,
      "Unprocessable Payload - Validation Error in Request Body. Invalid value: {value} for"
          + " {attribute}. Invalid Number",
      CommonErrorCode.RESUBMIT_WITH_VALID_PAYLOAD),

  /** Invalid enumeration value ({@code InvalidEnumerationException}). */
  INVALID_ENUMERATION(
      "400.422-8",
      400,
      "Unprocessable Payload - Validation Error in Request Body. Invalid value: {value} for"
          + " {attribute}. Unsupported/Invalid Enumeration",
      CommonErrorCode.RESUBMIT_WITH_VALID_PAYLOAD),

  /** Invalid resource id format ({@code InvalidIdException}). */
  INVALID_ID(
      "400.422-9",
      400,
      "Request URI Path Parameter Problem in http-GET to retrieve resource by ID."
          + " Invalid/unsupported ID value format: {id}",
      CommonErrorCode.RESUBMIT_WITH_VALID_PAYLOAD),

  /**
   * Aggregate api-validation failure ({@code AggregateApiValidationException}). Shares its code
   * with {@link #API_VALIDATION}; per-validator details ride in {@code errorDetail[]}.
   */
  AGGREGATE_API_VALIDATION(
      "400.422-98",
      400,
      "Unprocessable Payload - Api Validations Failed. See errorDetail",
      CommonErrorCode.RESUBMIT_WITH_VALID_PAYLOAD),

  /**
   * Single api-validation failure ({@code ApiValidationException}). Shares its code with
   * {@link #AGGREGATE_API_VALIDATION}.
   */
  API_VALIDATION(
      "400.422-98",
      400,
      "Unprocessable Payload - Api Validation Failed for {apiValidatorName}. Detail: {apiDetail}",
      CommonErrorCode.RESUBMIT_WITH_VALID_PAYLOAD),

  /**
   * Aggregate business-rule-validation failure ({@code AggregateBusinessValidationException}).
   * Shares its code with {@link #BUSINESS_VALIDATION}; per-rule details ride in
   * {@code errorDetail[]}.
   */
  AGGREGATE_BUSINESS_VALIDATION(
      "400.422-99",
      400,
      "Unprocessable Payload - Business Rule Validations Failed. See errorDetail",
      CommonErrorCode.RESUBMIT_WITH_VALID_PAYLOAD),

  /**
   * Single business-rule-validation failure ({@code BusinessValidationException}). Shares its
   * code with {@link #AGGREGATE_BUSINESS_VALIDATION}.
   */
  BUSINESS_VALIDATION(
      "400.422-99",
      400,
      "Unprocessable Payload - Business Rule Validation Failed for {bvrShortName}. Detail:"
          + " {bvrDetail}",
      CommonErrorCode.RESUBMIT_WITH_VALID_PAYLOAD),

  /** Missing If-Match header ({@code MissingIfMatchHeaderException}). */
  MISSING_IF_MATCH_HEADER(
      "400.428",
      428,
      "Not Acceptable. Missing/unsupported value in http-Request Header field: \"If-Match\"",
      "Resubmit the request with valid/supported If-Match header"),

  /** Catch-all client error ({@code OtherBadRequestException}). */
  OTHER_BAD_REQUEST(
      "400.999",
      400,
      "Bad Request. The request cannot be processed due to a client error not covered by a more"
          + " specific error code.",
      "Resubmit the request with valid/supported Request URI and/or payload data."),

  /** Unexpected internal error ({@code InternalSystemErrorException}). */
  INTERNAL_SYSTEM_ERROR(
      "500.001",
      500,
      "Internal System Error. An Unexpected Error Occurred while executing Module specific"
          + " Service Logic during accessing and/or context transformation of {attribute}, Error"
          + " Message: {message}",
      "Internal Processing Failure - System. Please contact System Admin."),

  /** Database not available ({@code DatabaseNotAvailableException}). */
  DATABASE_NOT_AVAILABLE(
      "500.100-503",
      500,
      "Database Not Available. Cannot access database.",
      "Database Problem. Cannot access database. Please contact System Admin."),

  /** Database timeout ({@code DatabaseTimeoutException}). */
  DATABASE_TIMEOUT(
      "500.100-504",
      500,
      "Database Timeout Problem.",
      "Database Problem. Database Timeout Problem. Please contact System Admin."),

  /** Database processing failure ({@code DatabaseProcessingException}). */
  DATABASE_PROCESSING(
      "500.100-999",
      500,
      "Database Processing Problem. dbErrorCode: {errorCode}, dbErrorMessage: {message}",
      "Database Processing Problem."),

  /** Kafka not available ({@code KafkaNotAvailableException}). */
  KAFKA_NOT_AVAILABLE(
      "500.200-503",
      500,
      "Message Streaming Platform Not Available. Cannot access Kafka.",
      "Message Streaming Platform Not Available. Cannot access Kafka. Please contact System"
          + " Admin."),

  /** Kafka timeout ({@code KafkaTimeoutException}). */
  KAFKA_TIMEOUT(
      "500.200-504",
      500,
      "Message Streaming Platform (Kafka) Timeout Problem.",
      "Message Streaming Problem. Message Streaming Platform Timeout Problem. Please contact"
          + " System Admin."),

  /** Kafka processing failure ({@code KafkaProcessingException}). */
  KAFKA_PROCESSING(
      "500.200-999",
      500,
      "Message Streaming Platform (Kafka) Processing Problem. errorCode: {errorCode},"
          + " errorMessage: {message}",
      "Message Streaming Platform (Kafka) Processing Problem"),

  /**
   * Dependent web service response validation failure
   * ({@code DependentWebServiceResponseValidationException}).
   */
  DEPENDENT_WEB_SERVICE_RESPONSE_VALIDATION(
      "500.502-001",
      500,
      "Dependent Web Service Response Validation Problem",
      "Dependent Web Service Problem. Dependent Web Service Response Validation Failed. Please"
          + " contact System Admin."),

  /** Dependent web service not available ({@code DependentWebServiceNotAvailableException}). */
  DEPENDENT_WEB_SERVICE_NOT_AVAILABLE(
      "500.502-503",
      500,
      "Dependent Web Service Not Available. Cannot access Dependent Web Service. Service-url:"
          + " {serviceUrl}",
      "Dependent Web Service Problem. Cannot access Dependent Web Service. Please contact System"
          + " Admin."),

  /** Dependent web service timeout ({@code DependentWebServiceTimeoutException}). */
  DEPENDENT_WEB_SERVICE_TIMEOUT(
      "500.502-504",
      500,
      "Dependent Web Service Timeout Problem. Service-url: {serviceUrl}",
      "Dependent Web Service Problem. Dependent Web Service Timeout Problem. Please contact"
          + " System Admin."),

  /** Dependent web service processing failure ({@code DependentWebServiceProcessingProblem}). */
  DEPENDENT_WEB_SERVICE_PROCESSING(
      "500.502-999",
      500,
      "Dependent Web Service Processing Problem.",
      "Dependent Web Service Processing Problem"),

  /**
   * Api-validation rule execution failure ({@code ApiValidationExecutionFailedException}).
   * Mirrors the source catalog's HTTP 400 despite the 500-class code — flagged, keep-or-fix
   * pending.
   */
  API_VALIDATION_EXECUTION_FAILED(
      "500.522-98",
      400,
      "Api Validation Rule Execution Failed. {apiValidatorName}. Detail: {failReason}",
      "Api Validation Rule Execution Failed. Please contact System Admin."),

  /**
   * Business-validation rule execution failure ({@code BusinessValidationExecutionFailedException}).
   * Mirrors the source catalog's HTTP 400 despite the 500-class code — flagged, keep-or-fix
   * pending.
   */
  BUSINESS_VALIDATION_EXECUTION_FAILED(
      "500.522-99",
      400,
      "Business Validation Rule Execution Failed. {bvrShortName}. Detail: {failReason}",
      "Business Validation Rule Execution Failed. Please contact System Admin.");

  /** Shared remedy of the payload-validation family. */
  private static final String RESUBMIT_WITH_VALID_PAYLOAD =
      "Resubmit the request with valid/supported payload data.";

  /** Shared remedy of the request-URI/path-parameter family. */
  private static final String RESUBMIT_WITH_VALID_REQUEST_URI =
      "Resubmit the request with valid/supported Request URI";

  private final String code;
  private final int httpStatus;
  private final String reasonTemplate;
  private final String remedy;

  CommonErrorCode(String code, int httpStatus, String reasonTemplate, String remedy) {
    this.code = code;
    this.httpStatus = httpStatus;
    this.reasonTemplate = reasonTemplate;
    this.remedy = remedy;
  }

  @Override
  public String code() {
    return code;
  }

  @Override
  public int httpStatus() {
    return httpStatus;
  }

  @Override
  public String reasonTemplate() {
    return reasonTemplate;
  }

  @Override
  public String remedy() {
    return remedy;
  }

  /**
   * Returns every catalog entry carrying the given wire code. Usually a single entry, but
   * deliberately shared codes ({@code 400.422-98}, {@code 400.422-99}) return both their
   * aggregate and single forms.
   */
  public static List<CommonErrorCode> findByCode(String code) {
    return Arrays.stream(values()).filter(entry -> entry.code.equals(code)).toList();
  }
}
