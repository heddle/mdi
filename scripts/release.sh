#!/usr/bin/env bash
# Releases MDI to Maven Central. Run it from a clone, on develop:
#
#   bash scripts/release.sh rehearse 1.3.0   build and test the release, and upload nothing
#   bash scripts/release.sh upload 1.3.0     build, sign and upload it, and tag it here
#   (look it over and click Publish at https://central.sonatype.com/publishing/deployments)
#   bash scripts/release.sh finish 1.3.0     push the tag, main and develop, and start the next version
#
# Until you click Publish, everything can be undone. Nothing is pushed to GitHub
# before "finish", which first checks that the release is on Maven Central.
#
# "upload" needs a GPG key, and your Central token in ~/.m2/settings.xml under
# the server id "central". The release is built in a temporary copy of the last
# commit, so a failure leaves this clone as it was.
set -euo pipefail

CENTRAL=${CENTRAL:-https://repo1.maven.org/maven2/io/github/heddle/mdi}
DEPLOYMENTS=https://central.sonatype.com/publishing/deployments

step() { printf '\n==> %s\n' "$*"; }
die()  { printf '\nERROR: %s\n' "$*" >&2; exit 1; }

COMMAND=${1:-}
VERSION=${2:-}
case "$COMMAND" in
  rehearse|upload|finish) ;;
  *) sed -n '2,8p' "$0" | sed 's/^# \{0,1\}//'; exit 1 ;;
esac
[[ $VERSION =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || die "give a version such as 1.3.0"
TAG=v$VERSION
NEXT=$(echo "$VERSION" | awk -F. '{ print $1 "." $2 "." $3 + 1 }')-SNAPSHOT

cd "$(git -C "$(dirname "$0")" rev-parse --show-toplevel)"

confirm() {
  local answer
  read -r -p "$1 (y/n) " answer
  [ "$answer" = y ] || { echo "Stopped. Nothing was changed."; exit 1; }
}

on_central() {
  curl -fsSL -m 30 -o /dev/null "$CENTRAL/$VERSION/mdi-$VERSION.$1" 2>/dev/null
}

# Replaces text that must occur exactly once: file, Perl pattern, replacement.
replace() {
  PATTERN=$2 WITH=$3 perl -0777 -i -pe '
    $n = s/$ENV{PATTERN}/$ENV{WITH}/g;
    END { die "expected one match for $ENV{PATTERN}, found " . ($n || 0) . "\n" if $n != 1 }' "$1" \
    || die "could not update $1"
}

# ----------------------------------------------------------------- checks

for tool in git mvn curl perl; do
  command -v "$tool" >/dev/null || die "$tool is not on the PATH"
done
[ "$(git rev-parse --abbrev-ref HEAD)" = develop ] || die "check out develop first"
[ -z "$(git status --porcelain --untracked-files=no)" ] || die "commit your changes first (git status)"
step "Looking at GitHub"
git fetch --quiet origin
git merge-base --is-ancestor origin/develop HEAD || die "develop is behind GitHub: git pull --ff-only"

# ----------------------------------------------------------------- finish

if [ "$COMMAND" = finish ]; then
  git rev-parse -q --verify "refs/tags/$TAG" >/dev/null || die "there is no tag $TAG here: upload the release first"
  step "Looking for $VERSION on Maven Central"
  on_central pom && on_central jar \
    || die "it is not there yet. After you click Publish it can take half an hour or more. Try again later."
  git merge-base --is-ancestor origin/main "$TAG" || die "main has commits that are not in $TAG"
  echo "Found it. This will push $TAG, main and develop, and start $NEXT."
  confirm "Go on?"

  # Safe to repeat if the push fails.
  git merge-base --is-ancestor "$TAG" HEAD || git merge --no-edit "$TAG"
  if grep -q "<version>$VERSION</version>" pom.xml; then
    replace pom.xml "(?<=<artifactId>mdi</artifactId>\n\t)<version>[^<]*</version>" "<version>$NEXT</version>"
    replace pom.xml "<api\.baseline\.version>[^<]*</api\.baseline\.version>" \
      "<api.baseline.version>$VERSION</api.baseline.version>"
    git commit --quiet -am "Start $NEXT and check the API against $VERSION"
  fi
  step "Pushing"
  git push --atomic origin "refs/tags/$TAG" "$TAG^{commit}:refs/heads/main" develop
  git push --quiet . "$TAG^{commit}:refs/heads/main" || echo "Your own main was not moved. GitHub's is up to date."
  step "MDI $VERSION is released, and develop is now $NEXT."
  exit 0
fi

# ----------------------------------------------------- rehearse and upload

git show HEAD:pom.xml | grep -q "<version>$VERSION-SNAPSHOT</version>" || die "pom.xml is not at $VERSION-SNAPSHOT"
if git rev-parse -q --verify "refs/tags/$TAG" >/dev/null; then
  die "the tag $TAG already exists. To upload again, drop the old deployment at
$DEPLOYMENTS and then run: git tag -d $TAG"
fi
[ -z "$(git ls-remote --tags origin "$TAG")" ] || die "the tag $TAG is already on GitHub"
git merge-base --is-ancestor origin/main HEAD || die "main has commits that are not in develop"
if on_central pom; then
  die "$VERSION is already on Maven Central, where a version can never be replaced"
fi
if [ "$COMMAND" = upload ]; then
  command -v gpg >/dev/null || die "gpg is not on the PATH"
  gpg --list-secret-keys 2>/dev/null | grep -q '^sec' || die "there is no GPG secret key"
  grep -q '<id>central</id>' ~/.m2/settings.xml 2>/dev/null || die "~/.m2/settings.xml has no server \"central\""
fi

echo "MDI $VERSION, from commit $(git log -1 --format='%h %s')"
if [ "$(git rev-list --count origin/develop..HEAD)" -gt 0 ]; then
  echo "It includes these commits, which are not on GitHub yet:"
  git log --format='  %h %s' origin/develop..HEAD
fi
if [ "$COMMAND" = upload ]; then
  confirm "Build, sign and upload it?"
  step "Unlocking your GPG key (enter the passphrase if asked)"
  GPG_TTY=$(tty) || true
  export GPG_TTY
  echo unlock | gpg --clearsign >/dev/null || die "the GPG key could not be unlocked"
fi

TEMP=$(mktemp -d)
COPY=$TEMP/mdi
trap 'git worktree remove --force "$COPY" 2>/dev/null || true; rm -rf "$TEMP"' EXIT
git worktree add --quiet --detach "$COPY" HEAD

step "Setting the version"
(
  cd "$COPY"
  replace pom.xml "<version>$VERSION-SNAPSHOT</version>" "<version>$VERSION</version>"
  replace README.md "(?<=<artifactId>mdi</artifactId>\n    )<version>[^<]*</version>" "<version>$VERSION</version>"
  if ! grep -qF "## [$VERSION]" CHANGELOG.md; then
    perl -0777 -ne 'exit(/^## \[Unreleased\]\s*(?=\S)(?!## \[)/m ? 0 : 1)' CHANGELOG.md \
      || die "CHANGELOG.md has nothing under Unreleased"
    replace CHANGELOG.md "## \[Unreleased\]\n" "## [Unreleased]

## [$VERSION] - $(date +%F)
"
  fi
  git --no-pager diff --unified=0
  git commit --quiet -am "Release $VERSION"
)

if [ "$COMMAND" = rehearse ]; then
  step "Building and testing, without signing or uploading"
  (cd "$COPY" && mvn -B -Prelease -Dgpg.skip clean verify)
  ls -l "$COPY"/target/mdi-"$VERSION"*.jar
  for kind in "" -sources -javadoc; do
    [ -s "$COPY/target/mdi-$VERSION$kind.jar" ] || die "mdi-$VERSION$kind.jar was not built"
  done
  step "The rehearsal passed. Nothing was signed, uploaded, tagged or changed."
  exit 0
fi

step "Building, testing, signing and uploading"
(cd "$COPY" && mvn -Prelease clean deploy) || die "the release was not completed, and this clone is unchanged.
If a deployment appeared at $DEPLOYMENTS, drop it before trying again."
git tag -a "$TAG" -m "$VERSION" "$(git -C "$COPY" rev-parse HEAD)"

step "Uploaded, but not published yet"
cat <<MSG
  1. Open $DEPLOYMENTS
  2. When $VERSION says VALIDATED, click Publish. This cannot be undone.
  3. When it is on Maven Central, run: bash scripts/release.sh finish $VERSION

To give up instead, click Drop there and run: git tag -d $TAG
MSG
