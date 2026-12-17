#include "json.h"

#include <cctype>
#include <cmath>
#include <cstdio>
#include <cstdlib>

namespace nostr {

static const Json kNullJson;

const Json &Json::operator[](size_t index) const {
    if (type_ != Type::Array || index >= items_.size()) {
        return kNullJson;
    }
    return items_[index];
}

const Json &Json::operator[](const std::string &key) const {
    if (type_ != Type::Object) {
        return kNullJson;
    }
    auto it = fields_.find(key);
    if (it == fields_.end()) {
        return kNullJson;
    }
    return orderedFields_[it->second].second;
}

void Json::set(const std::string &key, Json value) {
    type_ = Type::Object;
    auto it = fields_.find(key);
    if (it != fields_.end()) {
        orderedFields_[it->second].second = std::move(value);
        return;
    }
    fields_[key] = orderedFields_.size();
    orderedFields_.emplace_back(key, std::move(value));
}

void appendJsonString(std::string &out, const std::string &value) {
    out.push_back('"');
    for (unsigned char c : value) {
        switch (c) {
            case '"': out += "\\\""; break;
            case '\\': out += "\\\\"; break;
            case '\n': out += "\\n"; break;
            case '\r': out += "\\r"; break;
            case '\t': out += "\\t"; break;
            case '\b': out += "\\b"; break;
            case '\f': out += "\\f"; break;
            default:
                if (c < 0x20) {
                    char buf[7];
                    snprintf(buf, sizeof(buf), "\\u%04x", c);
                    out += buf;
                } else {
                    out.push_back((char) c);
                }
        }
    }
    out.push_back('"');
}

void Json::dumpTo(std::string &out) const {
    switch (type_) {
        case Type::Null: out += "null"; break;
        case Type::Bool: out += bool_ ? "true" : "false"; break;
        case Type::Number: {
            if (isInteger_) {
                out += std::to_string(integer_);
            } else if (std::floor(number_) == number_ && std::fabs(number_) < 9.007199254740992e15) {
                out += std::to_string((int64_t) number_);
            } else {
                char buf[32];
                snprintf(buf, sizeof(buf), "%.17g", number_);
                out += buf;
            }
            break;
        }
        case Type::String: appendJsonString(out, string_); break;
        case Type::Array: {
            out.push_back('[');
            for (size_t i = 0; i < items_.size(); i++) {
                if (i) out.push_back(',');
                items_[i].dumpTo(out);
            }
            out.push_back(']');
            break;
        }
        case Type::Object: {
            out.push_back('{');
            for (size_t i = 0; i < orderedFields_.size(); i++) {
                if (i) out.push_back(',');
                appendJsonString(out, orderedFields_[i].first);
                out.push_back(':');
                orderedFields_[i].second.dumpTo(out);
            }
            out.push_back('}');
            break;
        }
    }
}

std::string Json::dump() const {
    std::string out;
    dumpTo(out);
    return out;
}

namespace {

class Parser {
public:
    explicit Parser(const std::string &text) : s(text) {}

    bool parseDocument(Json &out) {
        skipWs();
        if (!parseValue(out, 0)) return false;
        skipWs();
        return pos == s.size();
    }

private:
    static constexpr int kMaxDepth = 64;
    const std::string &s;
    size_t pos = 0;

    void skipWs() {
        while (pos < s.size() && (s[pos] == ' ' || s[pos] == '\n' || s[pos] == '\r' || s[pos] == '\t')) pos++;
    }

    bool literal(const char *word) {
        size_t n = strlen(word);
        if (s.compare(pos, n, word) != 0) return false;
        pos += n;
        return true;
    }

    static void appendUtf8(std::string &out, uint32_t cp) {
        if (cp < 0x80) {
            out.push_back((char) cp);
        } else if (cp < 0x800) {
            out.push_back((char) (0xC0 | (cp >> 6)));
            out.push_back((char) (0x80 | (cp & 0x3F)));
        } else if (cp < 0x10000) {
            out.push_back((char) (0xE0 | (cp >> 12)));
            out.push_back((char) (0x80 | ((cp >> 6) & 0x3F)));
            out.push_back((char) (0x80 | (cp & 0x3F)));
        } else {
            out.push_back((char) (0xF0 | (cp >> 18)));
            out.push_back((char) (0x80 | ((cp >> 12) & 0x3F)));
            out.push_back((char) (0x80 | ((cp >> 6) & 0x3F)));
            out.push_back((char) (0x80 | (cp & 0x3F)));
        }
    }

    bool hex4(uint32_t &out) {
        if (pos + 4 > s.size()) return false;
        out = 0;
        for (int i = 0; i < 4; i++) {
            char c = s[pos++];
            out <<= 4;
            if (c >= '0' && c <= '9') out |= (uint32_t) (c - '0');
            else if (c >= 'a' && c <= 'f') out |= (uint32_t) (c - 'a' + 10);
            else if (c >= 'A' && c <= 'F') out |= (uint32_t) (c - 'A' + 10);
            else return false;
        }
        return true;
    }

    bool parseString(std::string &out) {
        if (s[pos] != '"') return false;
        pos++;
        while (pos < s.size()) {
            char c = s[pos++];
            if (c == '"') return true;
            if ((unsigned char) c < 0x20) return false;
            if (c != '\\') {
                out.push_back(c);
                continue;
            }
            if (pos >= s.size()) return false;
            char e = s[pos++];
            switch (e) {
                case '"': out.push_back('"'); break;
                case '\\': out.push_back('\\'); break;
                case '/': out.push_back('/'); break;
                case 'b': out.push_back('\b'); break;
                case 'f': out.push_back('\f'); break;
                case 'n': out.push_back('\n'); break;
                case 'r': out.push_back('\r'); break;
                case 't': out.push_back('\t'); break;
                case 'u': {
                    uint32_t cp;
                    if (!hex4(cp)) return false;
                    if (cp >= 0xD800 && cp <= 0xDBFF) {
                        uint32_t low;
                        if (pos + 2 > s.size() || s[pos] != '\\' || s[pos + 1] != 'u') return false;
                        pos += 2;
                        if (!hex4(low) || low < 0xDC00 || low > 0xDFFF) return false;
                        cp = 0x10000 + ((cp - 0xD800) << 10) + (low - 0xDC00);
                    } else if (cp >= 0xDC00 && cp <= 0xDFFF) {
                        return false;
                    }
                    appendUtf8(out, cp);
                    break;
                }
                default: return false;
            }
        }
        return false;
    }

    bool parseNumber(Json &out) {
        size_t start = pos;
        bool isInt = true;
        if (s[pos] == '-') pos++;
        while (pos < s.size() && isdigit((unsigned char) s[pos])) pos++;
        if (pos < s.size() && s[pos] == '.') {
            isInt = false;
            pos++;
            while (pos < s.size() && isdigit((unsigned char) s[pos])) pos++;
        }
        if (pos < s.size() && (s[pos] == 'e' || s[pos] == 'E')) {
            isInt = false;
            pos++;
            if (pos < s.size() && (s[pos] == '+' || s[pos] == '-')) pos++;
            while (pos < s.size() && isdigit((unsigned char) s[pos])) pos++;
        }
        std::string token = s.substr(start, pos - start);
        if (token.empty() || token == "-") return false;
        if (isInt && token.size() < 19) {
            out = Json((int64_t) strtoll(token.c_str(), nullptr, 10));
        } else {
            out = Json(strtod(token.c_str(), nullptr));
        }
        return true;
    }

    bool parseValue(Json &out, int depth) {
        if (depth > kMaxDepth || pos >= s.size()) return false;
        char c = s[pos];
        if (c == '{') {
            pos++;
            out = Json::object();
            skipWs();
            if (pos < s.size() && s[pos] == '}') { pos++; return true; }
            while (pos < s.size()) {
                skipWs();
                std::string key;
                if (pos >= s.size() || !parseString(key)) return false;
                skipWs();
                if (pos >= s.size() || s[pos++] != ':') return false;
                skipWs();
                Json value;
                if (!parseValue(value, depth + 1)) return false;
                out.set(key, std::move(value));
                skipWs();
                if (pos >= s.size()) return false;
                if (s[pos] == ',') { pos++; continue; }
                if (s[pos] == '}') { pos++; return true; }
                return false;
            }
            return false;
        }
        if (c == '[') {
            pos++;
            out = Json::array();
            skipWs();
            if (pos < s.size() && s[pos] == ']') { pos++; return true; }
            while (pos < s.size()) {
                skipWs();
                Json value;
                if (!parseValue(value, depth + 1)) return false;
                out.push(std::move(value));
                skipWs();
                if (pos >= s.size()) return false;
                if (s[pos] == ',') { pos++; continue; }
                if (s[pos] == ']') { pos++; return true; }
                return false;
            }
            return false;
        }
        if (c == '"') {
            std::string value;
            if (!parseString(value)) return false;
            out = Json(std::move(value));
            return true;
        }
        if (c == 't') { if (!literal("true")) return false; out = Json(true); return true; }
        if (c == 'f') { if (!literal("false")) return false; out = Json(false); return true; }
        if (c == 'n') { if (!literal("null")) return false; out = Json(); return true; }
        return parseNumber(out);
    }
};

}

bool Json::parse(const std::string &text, Json &out) {
    Parser parser(text);
    return parser.parseDocument(out);
}

}
