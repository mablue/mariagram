/*
 * Minimal JSON value used by the Nostr engine.
 * Serialization follows the NIP-01 escaping rules so event ids hash identically on every client.
 */

#ifndef NOSTR_JSON_H
#define NOSTR_JSON_H

#include <cstdint>
#include <cstring>
#include <map>
#include <memory>
#include <string>
#include <vector>

namespace nostr {

class Json {
public:
    enum class Type { Null, Bool, Number, String, Array, Object };

    Json() : type_(Type::Null) {}
    Json(std::nullptr_t) : type_(Type::Null) {}
    Json(bool value) : type_(Type::Bool), bool_(value) {}
    Json(int value) : type_(Type::Number), number_(value), isInteger_(true), integer_(value) {}
    Json(int64_t value) : type_(Type::Number), number_((double) value), isInteger_(true), integer_(value) {}
    Json(double value) : type_(Type::Number), number_(value) {}
    Json(const char *value) : type_(Type::String), string_(value) {}
    Json(std::string value) : type_(Type::String), string_(std::move(value)) {}

    static Json array() { Json j; j.type_ = Type::Array; return j; }
    static Json object() { Json j; j.type_ = Type::Object; return j; }

    static bool parse(const std::string &text, Json &out);

    Type type() const { return type_; }
    bool isNull() const { return type_ == Type::Null; }
    bool isString() const { return type_ == Type::String; }
    bool isNumber() const { return type_ == Type::Number; }
    bool isArray() const { return type_ == Type::Array; }
    bool isObject() const { return type_ == Type::Object; }
    bool isBool() const { return type_ == Type::Bool; }

    const std::string &str() const { return string_; }
    int64_t integer() const { return isInteger_ ? integer_ : (int64_t) number_; }
    bool boolean() const { return bool_; }

    size_t size() const { return type_ == Type::Array ? items_.size() : orderedFields_.size(); }
    const Json &operator[](size_t index) const;
    const Json &operator[](int index) const { return (*this)[(size_t) (index < 0 ? SIZE_MAX : (size_t) index)]; }
    const Json &operator[](const std::string &key) const;
    const Json &operator[](const char *key) const { return (*this)[std::string(key)]; }
    bool has(const std::string &key) const { return fields_.count(key) != 0; }

    void push(Json value) { type_ = Type::Array; items_.push_back(std::move(value)); }
    void set(const std::string &key, Json value);
    const std::vector<Json> &items() const { return items_; }
    const std::vector<std::pair<std::string, Json>> &fields() const { return orderedFields_; }

    std::string dump() const;

private:
    void dumpTo(std::string &out) const;

    Type type_;
    bool bool_ = false;
    double number_ = 0;
    bool isInteger_ = false;
    int64_t integer_ = 0;
    std::string string_;
    std::vector<Json> items_;
    std::map<std::string, size_t> fields_;
    std::vector<std::pair<std::string, Json>> orderedFields_;
};

void appendJsonString(std::string &out, const std::string &value);

}

#endif
