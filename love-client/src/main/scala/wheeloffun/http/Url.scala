package wheeloffun.http

import urldsl.language.{QueryParameters, UrlPart}
import urldsl.url.UrlStringGenerator

/** Where a request goes, after its client's base URL: a path, a query, or both, made with url-dsl
  * from their values, e.g. `Url(root / segment[String] / "values", id)`.
  */
final class Url private (
    /** Encoded, without the leading "/" of its path; a query alone starts with "?". */
    val encoded: String
) {
  override def toString: String = encoded
}

object Url {

  /** url-dsl's encoding (JavaScript's encodeURIComponent), but keeping the colons, which a path
    * may contain (RFC 3986), e.g. Google's custom methods ("/{id}:batchUpdate").
    */
  val generator: UrlStringGenerator = (s: String, encoding: String) =>
    UrlStringGenerator.default.encode(s, encoding).replace("%3A", ":")

  /** A path, or a path with a query (then `t` is a `UrlMatching` of both of their values). */
  def apply[T](part: UrlPart[T, ?], t: T): Url = new Url(part.createPart(t, generator))

  def apply(part: UrlPart[Unit, ?]): Url = apply(part, ())

  /** A query alone. */
  def apply[Q](query: QueryParameters[Q, ?], q: Q): Url =
    new Url("?" + query.createParamsString(q, generator))

  /** The base URL itself. */
  val empty: Url = new Url("")
}
