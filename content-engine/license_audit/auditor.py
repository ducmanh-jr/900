"""License auditing and provenance validation for commercial Android distribution."""

from sources.registry import LICENSES, SOURCES


class LicenseAuditError(ValueError):
    """Raised when content fails commercial license compliance."""


def validate_record_license(source_id: str, license_id: str | None = None) -> str:
    """Validate that a record's source and license permit commercial distribution.

    Returns the resolved license_id if valid; raises LicenseAuditError otherwise.
    """
    source = SOURCES.get(source_id)
    if source is None:
        raise LicenseAuditError(f"Unknown content source: '{source_id}'")

    resolved_license_id = license_id or source.license_id
    license_spec = LICENSES.get(resolved_license_id)
    if license_spec is None:
        raise LicenseAuditError(f"Unknown or unapproved license: '{resolved_license_id}'")

    if not license_spec.commercial_allowed:
        raise LicenseAuditError(
            f"License '{resolved_license_id}' does not allow commercial use (source='{source_id}')"
        )

    return resolved_license_id
