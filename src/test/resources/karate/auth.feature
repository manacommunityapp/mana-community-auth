Feature: Auth microservice communities, KYC, and security RBAC verification

  Background:
    * url baseUrl

  Scenario: Unauthenticated auth admin calls fail and community listing + KYC admin endpoints enforce RBAC
    Given path '/api/communities'
    When method GET
    Then status 200

    * configure headers = null
    Given path '/api/kyc/pending'
    When method GET
    Then match [401, 403] contains responseStatus

    Given path '/api/kyc/pending'
    And header Authorization = 'Bearer ' + residentToken
    When method GET
    Then status 403

    Given path '/api/kyc/pending'
    And header Authorization = 'Bearer ' + adminToken
    When method GET
    Then status 200
